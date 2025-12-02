package com.dathihi.subscription.service;

import com.dathihi.subscription.dto.*;
import com.dathihi.subscription.entity.SubscriptionPlan;
import com.dathihi.subscription.entity.SubscriptionStatus;
import com.dathihi.subscription.entity.UserSubscription;
import com.dathihi.subscription.repository.SubscriptionPlanRepository;
import com.dathihi.subscription.repository.UserSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionPlanRepository planRepository;
    private final UserSubscriptionRepository subscriptionRepository;
    private final SubscriptionEventPublisher eventPublisher;
    private final PaymentServiceClient paymentServiceClient;

    /**
     * Get all active subscription plans
     */
    @Cacheable(value = "subscription-plans", key = "'active-plans'")
    public List<SubscriptionPlanDto> getActivePlans() {
        log.info("Fetching all active subscription plans");
        List<SubscriptionPlan> plans = planRepository.findByIsActiveTrueOrderByDisplayOrder();
        return plans.stream()
                .map(this::convertToPlanDto)
                .collect(Collectors.toList());
    }

    /**
     * Get popular subscription plans
     */
    @Cacheable(value = "subscription-plans", key = "'popular-plans'")
    public List<SubscriptionPlanDto> getPopularPlans() {
        log.info("Fetching popular subscription plans");
        List<SubscriptionPlan> plans = planRepository.findByIsActiveTrueAndIsPopularTrueOrderByDisplayOrder();
        return plans.stream()
                .map(this::convertToPlanDto)
                .collect(Collectors.toList());
    }

    /**
     * Get subscription plan by code
     */
    @Cacheable(value = "subscription-plans", key = "'plan-' + #planCode")
    public SubscriptionPlanDto getPlanByCode(String planCode) {
        log.info("Fetching subscription plan by code: {}", planCode);
        SubscriptionPlan plan = planRepository.findByPlanCode(planCode)
                .orElseThrow(() -> new RuntimeException("Subscription plan not found: " + planCode));
        return convertToPlanDto(plan);
    }

    /**
     * Create new subscription for user
     */
    @Transactional
    @CacheEvict(value = {"user-subscriptions", "subscription-plans"}, allEntries = true)
    public UserSubscriptionDto createSubscription(SubscriptionRequest request, String userId) {
        log.info("Creating subscription for user: {} with plan: {}", userId, request.getPlanCode());

        // Validate user doesn't have active subscription
        Optional<UserSubscription> existingSubscription = subscriptionRepository.findActiveByUserId(userId);
        if (existingSubscription.isPresent() && !request.isAllowMultipleSubscriptions()) {
            throw new RuntimeException("User already has an active subscription");
        }

        // Get subscription plan
        SubscriptionPlan plan = planRepository.findByPlanCode(request.getPlanCode())
                .orElseThrow(() -> new RuntimeException("Subscription plan not found: " + request.getPlanCode()));

        // Create user subscription
        UserSubscription userSubscription = UserSubscription.builder()
                .userId(userId)
                .plan(plan)
                .status(SubscriptionStatus.ACTIVE)
                .autoRenewal(request.isAutoRenewal())
                .paymentMethodId(request.getPaymentMethodId())
                .startedAt(LocalDateTime.now())
                .build();

        // Handle trial if requested and available
        if (request.isStartTrial() && plan.getTrialAvailable() && plan.getTrialDays() > 0) {
            userSubscription.startTrial();
            log.info("Started trial for user: {} with {} days", userId, plan.getTrialDays());
        } else {
            // Set expiration for paid plans
            if (!plan.isFreePlan()) {
                userSubscription.setExpiresAt(LocalDateTime.now().plusDays(plan.getDurationDays()));
            }
        }

        // Save subscription
        userSubscription = subscriptionRepository.save(userSubscription);

        // Process initial payment for paid plans
        if (!plan.isFreePlan() && !userSubscription.isTrial()) {
            processInitialPayment(userSubscription, plan, request);
        }

        // Publish subscription created event
        eventPublisher.publishSubscriptionCreated(userSubscription);

        log.info("Successfully created subscription for user: {} with plan: {}", userId, request.getPlanCode());
        return convertToUserSubscriptionDto(userSubscription);
    }

    /**
     * Get user's current subscription
     */
    @Cacheable(value = "user-subscriptions", key = "'current-' + #userId")
    public UserSubscriptionDto getCurrentSubscription(String userId) {
        log.info("Fetching current subscription for user: {}", userId);

        Optional<UserSubscription> subscription = subscriptionRepository.findActiveByUserId(userId);
        return subscription.map(this::convertToUserSubscriptionDto)
                .orElse(null);
    }

    /**
     * Get all user subscriptions
     */
    @Cacheable(value = "user-subscriptions", key = "'all-' + #userId")
    public List<UserSubscriptionDto> getUserSubscriptions(String userId) {
        log.info("Fetching all subscriptions for user: {}", userId);

        List<UserSubscription> subscriptions = subscriptionRepository.findByUserId(userId);
        return subscriptions.stream()
                .map(this::convertToUserSubscriptionDto)
                .collect(Collectors.toList());
    }

    /**
     * Upgrade or change subscription plan
     */
    @Transactional
    @CacheEvict(value = {"user-subscriptions", "subscription-plans"}, allEntries = true)
    public UserSubscriptionDto changeSubscription(ChangeSubscriptionRequest request, String userId) {
        log.info("Changing subscription for user: {} to plan: {}", userId, request.getNewPlanCode());

        // Get current subscription
        UserSubscription currentSubscription = subscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new RuntimeException("No active subscription found for user: " + userId));

        // Get new plan
        SubscriptionPlan newPlan = planRepository.findByPlanCode(request.getNewPlanCode())
                .orElseThrow(() -> new RuntimeException("Subscription plan not found: " + request.getNewPlanCode()));

        // Cancel current subscription if requested
        if (request.isCancelCurrent()) {
            currentSubscription.markAsCancelled(request.getReason());
            subscriptionRepository.save(currentSubscription);
        }

        // Create new subscription
        UserSubscription newSubscription = UserSubscription.builder()
                .userId(userId)
                .plan(newPlan)
                .status(SubscriptionStatus.ACTIVE)
                .autoRenewal(request.isAutoRenewal())
                .paymentMethodId(request.getPaymentMethodId())
                .startedAt(LocalDateTime.now())
                .build();

        // Handle trial for new plan
        if (request.isStartTrial() && newPlan.getTrialAvailable() && newPlan.getTrialDays() > 0) {
            newSubscription.startTrial();
        } else {
            newSubscription.setExpiresAt(LocalDateTime.now().plusDays(newPlan.getDurationDays()));
        }

        // Save new subscription
        newSubscription = subscriptionRepository.save(newSubscription);

        // Process payment if needed
        if (!newPlan.isFreePlan() && !newSubscription.isTrial()) {
            processInitialPayment(newSubscription, newPlan, request.toSubscriptionRequest());
        }

        // Publish subscription changed event
        eventPublisher.publishSubscriptionChanged(currentSubscription, newSubscription);

        log.info("Successfully changed subscription for user: {} to plan: {}", userId, request.getNewPlanCode());
        return convertToUserSubscriptionDto(newSubscription);
    }

    /**
     * Cancel subscription
     */
    @Transactional
    @CacheEvict(value = {"user-subscriptions", "subscription-plans"}, allEntries = true)
    public void cancelSubscription(String userId, String reason) {
        log.info("Cancelling subscription for user: {} with reason: {}", userId, reason);

        UserSubscription subscription = subscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new RuntimeException("No active subscription found for user: " + userId));

        subscription.markAsCancelled(reason);
        subscriptionRepository.save(subscription);

        // Publish subscription cancelled event
        eventPublisher.publishSubscriptionCancelled(subscription);

        log.info("Successfully cancelled subscription for user: {}", userId);
    }

    /**
     * Renew subscription
     */
    @Transactional
    @CacheEvict(value = {"user-subscriptions", "subscription-plans"}, allEntries = true)
    public UserSubscriptionDto renewSubscription(String userId) {
        log.info("Renewing subscription for user: {}", userId);

        UserSubscription subscription = subscriptionRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new RuntimeException("No active subscription found for user: " + userId));

        // Check if auto-renewal is enabled
        if (!subscription.getAutoRenewal()) {
            throw new RuntimeException("Auto-renewal is not enabled for this subscription");
        }

        // Check if subscription can be renewed
        if (!subscription.canRenew()) {
            throw new RuntimeException("Subscription cannot be renewed due to plan limitations");
        }

        // Process renewal payment
        SubscriptionPlan plan = subscription.getPlan();
        if (!plan.isFreePlan()) {
            processRenewalPayment(subscription, plan);
        }

        // Extend subscription
        subscription.extendSubscription(plan.getDurationDays());
        subscriptionRepository.save(subscription);

        // Publish subscription renewed event
        eventPublisher.publishSubscriptionRenewed(subscription);

        log.info("Successfully renewed subscription for user: {}", userId);
        return convertToUserSubscriptionDto(subscription);
    }

    /**
     * Check if user has access to specific feature
     */
    @Cacheable(value = "user-features", key = "#userId + '-' + #feature")
    public boolean hasFeatureAccess(String userId, String feature) {
        log.debug("Checking feature access for user: {} and feature: {}", userId, feature);

        Optional<UserSubscription> subscriptionOpt = subscriptionRepository.findActiveByUserId(userId);
        if (subscriptionOpt.isEmpty()) {
            return false;
        }

        UserSubscription subscription = subscriptionOpt.get();
        SubscriptionPlan plan = subscription.getPlan();

        // Free plan has basic features
        if (plan.isFreePlan()) {
            return List.of("basic_book_access", "limited_search", "basic_support").contains(feature);
        }

        return plan.hasFeature(feature);
    }

    /**
     * Get subscription statistics
     */
    public SubscriptionStatisticsDto getSubscriptionStatistics() {
        log.info("Fetching subscription statistics");

        long totalSubscriptions = subscriptionRepository.countActivePaidSubscriptions();
        long trialSubscriptions = subscriptionRepository.countActiveTrialSubscriptions();

        // Count by plan
        List<SubscriptionPlan> plans = planRepository.findByIsActiveTrueOrderByDisplayOrder();
        var planStats = plans.stream()
                .collect(Collectors.toMap(
                        SubscriptionPlan::getPlanCode,
                        plan -> subscriptionRepository.countActiveSubscriptionsByPlan(plan.getId())
                ));

        return SubscriptionStatisticsDto.builder()
                .totalActiveSubscriptions(totalSubscriptions)
                .activeTrialSubscriptions(trialSubscriptions)
                .activePaidSubscriptions(totalSubscriptions - trialSubscriptions)
                .subscriptionsByPlan(planStats)
                .build();
    }

    /**
     * Search subscription plans
     */
    public List<SubscriptionPlanDto> searchPlans(String searchTerm) {
        log.info("Searching subscription plans with term: {}", searchTerm);

        List<SubscriptionPlan> plans = planRepository.searchActivePlans(searchTerm);
        return plans.stream()
                .map(this::convertToPlanDto)
                .collect(Collectors.toList());
    }

    /**
     * Get paginated subscriptions for admin
     */
    public Page<UserSubscriptionDto> getSubscriptionsByStatus(SubscriptionStatus status, Pageable pageable) {
        log.info("Fetching subscriptions by status: {} with pagination", status);

        Page<UserSubscription> subscriptions = subscriptionRepository.findByStatus(status, pageable);
        return subscriptions.map(this::convertToUserSubscriptionDto);
    }

    // Private helper methods
    private SubscriptionPlanDto convertToPlanDto(SubscriptionPlan plan) {
        return SubscriptionPlanDto.builder()
                .id(plan.getId())
                .planCode(plan.getPlanCode())
                .name(plan.getName())
                .price(plan.getPrice())
                .durationDays(plan.getDurationDays())
                .description(plan.getDescription())
                .features(plan.getFeatures())
                .contentLimit(plan.getContentLimit())
                .concurrentDevices(plan.getConcurrentDevices())
                .isActive(plan.getIsActive())
                .trialAvailable(plan.getTrialAvailable())
                .trialDays(plan.getTrialDays())
                .isPopular(plan.getIsPopular())
                .displayOrder(plan.getDisplayOrder())
                .isFreePlan(plan.isFreePlan())
                .build();
    }

    private UserSubscriptionDto convertToUserSubscriptionDto(UserSubscription subscription) {
        return UserSubscriptionDto.builder()
                .id(subscription.getId())
                .userId(subscription.getUserId())
                .plan(convertToPlanDto(subscription.getPlan()))
                .status(subscription.getStatus())
                .startedAt(subscription.getStartedAt())
                .expiresAt(subscription.getExpiresAt())
                .cancelledAt(subscription.getCancelledAt())
                .autoRenewal(subscription.getAutoRenewal())
                .paymentMethodId(subscription.getPaymentMethodId())
                .lastPaymentAt(subscription.getLastPaymentAt())
                .lastAmount(subscription.getLastAmount())
                .nextBillingAt(subscription.getNextBillingAt())
                .trialStartedAt(subscription.getTrialStartedAt())
                .trialEndsAt(subscription.getTrialEndsAt())
                .isTrial(subscription.getIsTrial())
                .renewalCount(subscription.getRenewalCount())
                .gracePeriodEndsAt(subscription.getGracePeriodEndsAt())
                .cancellationReason(subscription.getCancellationReason())
                .isActive(subscription.isActive())
                .isExpired(subscription.isExpired())
                .remainingDays(subscription.getRemainingDays())
                .build();
    }

    private void processInitialPayment(UserSubscription subscription, SubscriptionPlan plan, SubscriptionRequest request) {
        try {
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .amount(plan.getPrice())
                    .currency("USD")
                    .description("Subscription: " + plan.getName())
                    .paymentMethodId(request.getPaymentMethodId())
                    .referenceId(subscription.getId().toString())
                    .referenceType("SUBSCRIPTION")
                    .userId(subscription.getUserId())
                    .build();

            // Call payment service (this would be an API call to payment-service)
            PaymentResponse paymentResponse = paymentServiceClient.processPayment(paymentRequest);

            if (paymentResponse.isSuccessful()) {
                subscription.setLastPaymentAt(LocalDateTime.now());
                subscription.setLastAmount(plan.getPrice());
            }

        } catch (Exception e) {
            log.error("Failed to process initial payment for subscription: {}", subscription.getId(), e);
            throw new RuntimeException("Payment processing failed: " + e.getMessage());
        }
    }

    private void processRenewalPayment(UserSubscription subscription, SubscriptionPlan plan) {
        try {
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .amount(plan.getPrice())
                    .currency("USD")
                    .description("Subscription Renewal: " + plan.getName())
                    .paymentMethodId(subscription.getPaymentMethodId())
                    .referenceId(subscription.getId().toString())
                    .referenceType("SUBSCRIPTION_RENEWAL")
                    .userId(subscription.getUserId())
                    .build();

            PaymentResponse paymentResponse = paymentServiceClient.processPayment(paymentRequest);

            if (paymentResponse.isSuccessful()) {
                subscription.setLastPaymentAt(LocalDateTime.now());
                subscription.setLastAmount(plan.getPrice());
            }

        } catch (Exception e) {
            log.error("Failed to process renewal payment for subscription: {}", subscription.getId(), e);
            throw new RuntimeException("Renewal payment processing failed: " + e.getMessage());
        }
    }
}