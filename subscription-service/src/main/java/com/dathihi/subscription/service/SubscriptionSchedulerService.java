package com.dathihi.subscription.service;

import com.dathihi.subscription.entity.SubscriptionStatus;
import com.dathihi.subscription.entity.UserSubscription;
import com.dathihi.subscription.repository.SubscriptionPlanRepository;
import com.dathihi.subscription.repository.UserSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionSchedulerService {

    private final UserSubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionService subscriptionService;
    private final NotificationServiceClient notificationServiceClient;
    private final PaymentServiceClient paymentServiceClient;

    /**
     * Process expiring subscriptions (runs daily at 9:00 AM)
     */
    @Scheduled(cron = "0 0 9 * * ?")
    @Transactional
    public void processExpiringSubscriptions() {
        log.info("Starting to process expiring subscriptions");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusDays(1);
        LocalDateTime sevenDaysFromNow = now.plusDays(7);

        // Find subscriptions expiring tomorrow
        List<UserSubscription> expiringTomorrow = subscriptionRepository
                .findSubscriptionsExpiringBetween(now, tomorrow);

        // Find subscriptions expiring in 7 days
        List<UserSubscription> expiringInSevenDays = subscriptionRepository
                .findSubscriptionsExpiringBetween(tomorrow, sevenDaysFromNow);

        // Process subscriptions expiring tomorrow
        expiringTomorrow.forEach(subscription -> {
            try {
                handleExpiringSubscription(subscription, 1);
            } catch (Exception e) {
                log.error("Error processing expiring subscription: {}", subscription.getId(), e);
            }
        });

        // Process subscriptions expiring in 7 days
        expiringInSevenDays.forEach(subscription -> {
            try {
                handleExpiringSubscription(subscription, 7);
            } catch (Exception e) {
                log.error("Error processing expiring subscription: {}", subscription.getId(), e);
            }
        });

        log.info("Completed processing expiring subscriptions. Tomorrow: {}, 7 days: {}",
                expiringTomorrow.size(), expiringInSevenDays.size());
    }

    /**
     * Process subscription renewals (runs daily at 10:00 AM)
     */
    @Scheduled(cron = "0 0 10 * * ?")
    @Transactional
    public void processSubscriptionRenewals() {
        log.info("Starting to process subscription renewals");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusDays(1);

        // Find upcoming renewals
        List<UserSubscription> upcomingRenewals = subscriptionRepository
                .findUpcomingRenewals(now, tomorrow);

        log.info("Found {} subscriptions to renew", upcomingRenewals.size());

        upcomingRenewals.parallelStream().forEach(subscription -> {
            try {
                processSubscriptionRenewal(subscription);
            } catch (Exception e) {
                log.error("Error renewing subscription: {}", subscription.getId(), e);
            }
        });

        log.info("Completed processing subscription renewals");
    }

    /**
     * Process expired trials (runs daily at 11:00 AM)
     */
    @Scheduled(cron = "0 0 11 * * ?")
    @Transactional
    public void processExpiredTrials() {
        log.info("Starting to process expired trials");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime yesterday = now.minusDays(1);

        // Find expired trials
        List<UserSubscription> expiredTrials = subscriptionRepository
                .findTrialsExpiringBetween(yesterday, now);

        log.info("Found {} expired trials to process", expiredTrials.size());

        expiredTrials.forEach(subscription -> {
            try {
                handleExpiredTrial(subscription);
            } catch (Exception e) {
                log.error("Error processing expired trial: {}", subscription.getId(), e);
            }
        });

        log.info("Completed processing expired trials");
    }

    /**
     * Process grace period expirations (runs daily at 12:00 PM)
     */
    @Scheduled(cron = "0 0 12 * * ?")
    @Transactional
    public void processGracePeriodExpirations() {
        log.info("Starting to process grace period expirations");

        LocalDateTime now = LocalDateTime.now();

        // Find subscriptions with expired grace periods
        List<UserSubscription> expiredGracePeriods = subscriptionRepository
                .findSubscriptionsWithExpiredGracePeriod(now);

        log.info("Found {} subscriptions with expired grace periods", expiredGracePeriods.size());

        expiredGracePeriods.forEach(subscription -> {
            try {
                handleExpiredGracePeriod(subscription);
            } catch (Exception e) {
                log.error("Error processing expired grace period: {}", subscription.getId(), e);
            }
        });

        log.info("Completed processing grace period expirations");
    }

    /**
     * Send renewal reminders (runs daily at 2:00 PM)
     */
    @Scheduled(cron = "0 0 14 * * ?")
    @Transactional
    public void sendRenewalReminders() {
        log.info("Starting to send renewal reminders");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sevenDaysFromNow = now.plusDays(7);
        LocalDateTime threeDaysFromNow = now.plusDays(3);
        LocalDateTime oneDayFromNow = now.plusDays(1);

        // Find subscriptions expiring soon
        List<UserSubscription> expiringIn7Days = subscriptionRepository
                .findSubscriptionsExpiringBetween(now, sevenDaysFromNow);

        // Send reminders based on time remaining
        expiringIn7Days.forEach(subscription -> {
            try {
                int daysRemaining = subscription.getRemainingDays();
                if (daysRemaining <= 1) {
                    sendRenewalReminder(subscription, 1);
                } else if (daysRemaining <= 3) {
                    sendRenewalReminder(subscription, 3);
                } else if (daysRemaining <= 7) {
                    sendRenewalReminder(subscription, 7);
                }
            } catch (Exception e) {
                log.error("Error sending renewal reminder for subscription: {}", subscription.getId(), e);
            }
        });

        log.info("Completed sending renewal reminders");
    }

    /**
     * Process subscription analytics (runs daily at 3:00 PM)
     */
    @Scheduled(cron = "0 0 15 * * ?")
    @Transactional
    public void processSubscriptionAnalytics() {
        log.info("Starting to process subscription analytics");

        try {
            // Calculate daily statistics
            LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
            LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);

            List<UserSubscription> newSubscriptions = subscriptionRepository
                    .findSubscriptionsCreatedBetween(startOfDay, endOfDay);

            List<UserSubscription> expiredSubscriptions = subscriptionRepository
                    .findSubscriptionsExpiringBetween(startOfDay, endOfDay);

            // Publish analytics event
            publishAnalyticsEvent(newSubscriptions.size(), expiredSubscriptions.size());

            log.info("Processed analytics - New: {}, Expired: {}", newSubscriptions.size(), expiredSubscriptions.size());

        } catch (Exception e) {
            log.error("Error processing subscription analytics", e);
        }
    }

    /**
     * Cleanup old cancelled subscriptions (runs weekly on Sunday at 1:00 AM)
     */
    @Scheduled(cron = "0 0 1 ? * SUN")
    @Transactional
    public void cleanupOldSubscriptions() {
        log.info("Starting to cleanup old cancelled subscriptions");

        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        // This would require a custom query to find and archive old subscriptions
        // For now, we'll just log the operation
        log.info("Would cleanup subscriptions cancelled before: {}", thirtyDaysAgo);
    }

    // Private helper methods
    private void handleExpiringSubscription(UserSubscription subscription, int daysRemaining) {
        log.info("Handling expiring subscription: {} ({} days remaining)", subscription.getId(), daysRemaining);

        if (subscription.getAutoRenewal() && subscription.canRenew()) {
            // Auto-renewal is enabled - no action needed, will be processed by renewal scheduler
            log.info("Subscription {} has auto-renewal enabled", subscription.getId());
        } else {
            // No auto-renewal - send reminder
            sendRenewalReminder(subscription, daysRemaining);

            // Also send notification to notification service
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("SUBSCRIPTION_EXPIRING")
                    .title("Subscription Expiring Soon")
                    .message(String.format("Your %s subscription will expire in %d days. Please renew to continue enjoying premium features.",
                            subscription.getPlan().getName(), daysRemaining))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "daysRemaining", daysRemaining,
                            "expiresAt", subscription.getExpiresAt().toString()
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);
        }
    }

    private void processSubscriptionRenewal(UserSubscription subscription) {
        log.info("Processing renewal for subscription: {}", subscription.getId());

        try {
            if (!subscription.getAutoRenewal()) {
                log.info("Auto-renewal is disabled for subscription: {}", subscription.getId());
                return;
            }

            if (!subscription.canRenew()) {
                log.warn("Subscription {} cannot be renewed - plan limit reached", subscription.getId());
                sendRenewalFailureNotification(subscription, "Renewal limit reached");
                return;
            }

            // Process payment
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .amount(subscription.getPlan().getPrice())
                    .currency("USD")
                    .description("Subscription Renewal: " + subscription.getPlan().getName())
                    .paymentMethodId(subscription.getPaymentMethodId())
                    .referenceId(subscription.getId().toString())
                    .referenceType("SUBSCRIPTION_RENEWAL")
                    .userId(subscription.getUserId())
                    .build();

            PaymentResponse paymentResponse = paymentServiceClient.processPayment(paymentRequest);

            if (paymentResponse.isSuccessful()) {
                // Update subscription
                subscription.setLastPaymentAt(LocalDateTime.now());
                subscription.setLastAmount(subscription.getPlan().getPrice());
                subscription.extendSubscription(subscription.getPlan().getDurationDays());

                subscriptionRepository.save(subscription);

                // Send renewal success notification
                sendRenewalSuccessNotification(subscription);

                log.info("Successfully renewed subscription: {}", subscription.getId());
            } else {
                // Payment failed - mark as past due and start grace period
                handleRenewalFailure(subscription, paymentResponse.getErrorMessage());
            }

        } catch (Exception e) {
            log.error("Error processing renewal for subscription: {}", subscription.getId(), e);
            handleRenewalFailure(subscription, e.getMessage());
        }
    }

    private void handleRenewalFailure(UserSubscription subscription, String reason) {
        log.warn("Renewal failed for subscription: {} - Reason: {}", subscription.getId(), reason);

        // Mark as past due and start grace period
        subscription.setStatus(SubscriptionStatus.PAST_DUE);
        subscription.setGracePeriodEndsAt(LocalDateTime.now().plusDays(7));
        subscriptionRepository.save(subscription);

        // Send failure notification
        sendRenewalFailureNotification(subscription, reason);
    }

    private void handleExpiredTrial(UserSubscription subscription) {
        log.info("Handling expired trial for subscription: {}", subscription.getId());

        if (subscription.isTrialActive()) {
            subscription.endTrial();

            // If it's not a free plan, mark as expired or allow grace period
            if (!subscription.getPlan().isFreePlan()) {
                subscription.setStatus(SubscriptionStatus.PAST_DUE);
                subscription.setGracePeriodEndsAt(LocalDateTime.now().plusDays(3));
            }

            subscriptionRepository.save(subscription);

            // Send trial expired notification
            sendTrialExpiredNotification(subscription);

            log.info("Processed expired trial for subscription: {}", subscription.getId());
        }
    }

    private void handleExpiredGracePeriod(UserSubscription subscription) {
        log.info("Handling expired grace period for subscription: {}", subscription.getId());

        subscription.setStatus(SubscriptionStatus.EXPIRED);
        subscriptionRepository.save(subscription);

        // Send expired notification
        sendSubscriptionExpiredNotification(subscription);

        log.info("Marked subscription as expired: {}", subscription.getId());
    }

    private void sendRenewalReminder(UserSubscription subscription, int daysRemaining) {
        try {
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("RENEWAL_REMINDER")
                    .title("Subscription Renewal Reminder")
                    .message(String.format("Your %s subscription will expire in %d days. Renew now to continue enjoying premium features!",
                            subscription.getPlan().getName(), daysRemaining))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "daysRemaining", daysRemaining,
                            "renewalUrl", "/subscription/renew/" + subscription.getId()
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);

        } catch (Exception e) {
            log.error("Error sending renewal reminder for subscription: {}", subscription.getId(), e);
        }
    }

    private void sendRenewalSuccessNotification(UserSubscription subscription) {
        try {
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("RENEWAL_SUCCESS")
                    .title("Subscription Renewed")
                    .message(String.format("Your %s subscription has been successfully renewed. Enjoy another month of premium access!",
                            subscription.getPlan().getName()))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "nextBillingAt", subscription.getNextBillingAt().toString()
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);

        } catch (Exception e) {
            log.error("Error sending renewal success notification for subscription: {}", subscription.getId(), e);
        }
    }

    private void sendRenewalFailureNotification(UserSubscription subscription, String reason) {
        try {
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("RENEWAL_FAILURE")
                    .title("Subscription Renewal Failed")
                    .message(String.format("We couldn't renew your %s subscription. Please update your payment method to continue enjoying premium features. Reason: %s",
                            subscription.getPlan().getName(), reason))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "reason", reason,
                            "updatePaymentUrl", "/payment/methods"
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);

        } catch (Exception e) {
            log.error("Error sending renewal failure notification for subscription: {}", subscription.getId(), e);
        }
    }

    private void sendTrialExpiredNotification(UserSubscription subscription) {
        try {
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("TRIAL_EXPIRED")
                    .title("Trial Period Ended")
                    .message(String.format("Your trial period for %s has ended. Subscribe now to continue enjoying premium features!",
                            subscription.getPlan().getName()))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "subscribeUrl", "/subscription/plans"
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);

        } catch (Exception e) {
            log.error("Error sending trial expired notification for subscription: {}", subscription.getId(), e);
        }
    }

    private void sendSubscriptionExpiredNotification(UserSubscription subscription) {
        try {
            NotificationRequest notification = NotificationRequest.builder()
                    .userId(subscription.getUserId())
                    .type("SUBSCRIPTION_EXPIRED")
                    .title("Subscription Expired")
                    .message(String.format("Your %s subscription has expired. Subscribe again to continue enjoying premium features!",
                            subscription.getPlan().getName()))
                    .metadata(java.util.Map.of(
                            "subscriptionId", subscription.getId(),
                            "planName", subscription.getPlan().getName(),
                            "subscribeUrl", "/subscription/plans"
                    ))
                    .build();

            notificationServiceClient.sendNotification(notification);

        } catch (Exception e) {
            log.error("Error sending subscription expired notification for subscription: {}", subscription.getId(), e);
        }
    }

    private void publishAnalyticsEvent(int newSubscriptions, int expiredSubscriptions) {
        try {
            // This would publish to Kafka/Analytics service
            log.info("Publishing analytics event - New: {}, Expired: {}", newSubscriptions, expiredSubscriptions);
        } catch (Exception e) {
            log.error("Error publishing analytics event", e);
        }
    }
}