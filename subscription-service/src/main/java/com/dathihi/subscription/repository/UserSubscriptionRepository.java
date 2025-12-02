package com.dathihi.subscription.repository;

import com.dathihi.subscription.entity.SubscriptionStatus;
import com.dathihi.subscription.entity.UserSubscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, Long> {

    Optional<UserSubscription> findByUserIdAndStatus(String userId, SubscriptionStatus status);

    List<UserSubscription> findByUserId(String userId);

    Optional<UserSubscription> findActiveByUserId(String userId);

    @Query("SELECT us FROM UserSubscription us WHERE us.userId = :userId AND us.status IN (:statuses) ORDER BY us.createdAt DESC")
    List<UserSubscription> findByUserIdAndStatuses(@Param("userId") String userId,
                                                   @Param("statuses") List<SubscriptionStatus> statuses);

    @Query("SELECT us FROM UserSubscription us WHERE us.userId = :userId AND us.isActive = true AND (us.expiresAt IS NULL OR us.expiresAt > :now)")
    Optional<UserSubscription> findActiveSubscription(@Param("userId") String userId,
                                                     @Param("now") LocalDateTime now);

    @Query("SELECT us FROM UserSubscription us WHERE us.userId = :userId AND us.isTrial = true AND us.trialEndsAt > :now")
    Optional<UserSubscription> findActiveTrial(@Param("userId") String userId,
                                              @Param("now") LocalDateTime now);

    @Query("SELECT us FROM UserSubscription us WHERE us.expiresAt BETWEEN :startDate AND :endDate AND us.status = 'ACTIVE'")
    List<UserSubscription> findSubscriptionsExpiringBetween(@Param("startDate") LocalDateTime startDate,
                                                          @Param("endDate") LocalDateTime endDate);

    @Query("SELECT us FROM UserSubscription us WHERE us.expiresAt BETWEEN :startDate AND :endDate AND us.status IN ('ACTIVE', 'TRIAL') AND us.autoRenewal = false")
    List<UserSubscription> findSubscriptionsExpiringWithoutRenewal(@Param("startDate") LocalDateTime startDate,
                                                                   @Param("endDate") LocalDateTime endDate);

    @Query("SELECT us FROM UserSubscription us WHERE us.nextBillingAt BETWEEN :startDate AND :endDate AND us.autoRenewal = true AND us.status = 'ACTIVE'")
    List<UserSubscription> findUpcomingRenewals(@Param("startDate") LocalDateTime startDate,
                                               @Param("endDate") LocalDateTime endDate);

    @Query("SELECT us FROM UserSubscription us WHERE us.userId = :userId AND us.status IN ('CANCELLED', 'EXPIRED') ORDER BY us.updatedAt DESC")
    List<UserSubscription> findSubscriptionHistory(@Param("userId") String userId);

    @Query("SELECT COUNT(us) FROM UserSubscription us WHERE us.plan.id = :planId AND us.status = 'ACTIVE'")
    long countActiveSubscriptionsByPlan(@Param("planId") Long planId);

    @Query("SELECT us FROM UserSubscription us WHERE us.isTrial = true AND us.trialEndsAt BETWEEN :startDate AND :endDate")
    List<UserSubscription> findTrialsExpiringBetween(@Param("startDate") LocalDateTime startDate,
                                                     @Param("endDate") LocalDateTime endDate);

    @Query("SELECT us FROM UserSubscription us WHERE us.status = 'PAST_DUE' AND us.gracePeriodEndsAt > :now")
    List<UserSubscription> findSubscriptionsInGracePeriod(@Param("now") LocalDateTime now);

    @Query("SELECT us FROM UserSubscription us WHERE us.status = 'PAST_DUE' AND us.gracePeriodEndsAt <= :now")
    List<UserSubscription> findSubscriptionsWithExpiredGracePeriod(@Param("now") LocalDateTime now);

    @Query("SELECT us FROM UserSubscription us WHERE us.paymentMethodId = :paymentMethodId ORDER BY us.createdAt DESC")
    List<UserSubscription> findByPaymentMethodId(@Param("paymentMethodId") String paymentMethodId);

    @Query("SELECT COUNT(us) FROM UserSubscription us WHERE us.userId = :userId AND us.status IN ('ACTIVE', 'TRIAL')")
    long countActiveSubscriptionsByUser(@Param("userId") String userId);

    @Query("SELECT us FROM UserSubscription us WHERE us.status = :status ORDER BY us.updatedAt DESC")
    Page<UserSubscription> findByStatus(@Param("status") SubscriptionStatus status, Pageable pageable);

    @Query("SELECT us FROM UserSubscription us WHERE us.createdAt BETWEEN :startDate AND :endDate")
    List<UserSubscription> findSubscriptionsCreatedBetween(@Param("startDate") LocalDateTime startDate,
                                                          @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(us) FROM UserSubscription us WHERE us.status = 'ACTIVE' AND us.isTrial = false")
    long countActivePaidSubscriptions();

    @Query("SELECT COUNT(us) FROM UserSubscription us WHERE us.status = 'ACTIVE' AND us.isTrial = true")
    long countActiveTrialSubscriptions();

    boolean existsByUserIdAndStatus(String userId, SubscriptionStatus status);
}