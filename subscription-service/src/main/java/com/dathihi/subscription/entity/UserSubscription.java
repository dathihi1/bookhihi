package com.dathihi.subscription.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_subscriptions",
       indexes = {
           @Index(name = "idx_user_id", columnList = "userId"),
           @Index(name = "idx_status", columnList = "status"),
           @Index(name = "idx_plan_id", columnList = "planId"),
           @Index(name = "idx_expires_at", columnList = "expiresAt")
       })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus status;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "auto_renewal", nullable = false)
    private Boolean autoRenewal = true;

    @Column(name = "payment_method_id", length = 100)
    private String paymentMethodId;

    @Column(name = "last_payment_at")
    private LocalDateTime lastPaymentAt;

    @Column(name = "last_amount", precision = 10, scale = 2)
    private BigDecimal lastAmount;

    @Column(name = "next_billing_at")
    private LocalDateTime nextBillingAt;

    @Column(name = "trial_started_at")
    private LocalDateTime trialStartedAt;

    @Column(name = "trial_ends_at")
    private LocalDateTime trialEndsAt;

    @Column(name = "is_trial")
    private Boolean isTrial = false;

    @Column(name = "renewal_count")
    private Integer renewalCount = 0;

    @Column(name = "grace_period_ends_at")
    private LocalDateTime gracePeriodEndsAt;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (status == null) {
            status = SubscriptionStatus.ACTIVE;
        }
        if (autoRenewal == null) {
            autoRenewal = true;
        }
        if (renewalCount == null) {
            renewalCount = 0;
        }
        if (isTrial == null) {
            isTrial = false;
        }
        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }
        if (expiresAt == null && plan != null) {
            expiresAt = startedAt.plusDays(plan.getDurationDays());
        }
        if (nextBillingAt == null && expiresAt != null && autoRenewal) {
            nextBillingAt = expiresAt.minusDays(7);  // 7 days before expiry
        }
    }

    // Helper methods
    public boolean isActive() {
        LocalDateTime now = LocalDateTime.now();
        return status == SubscriptionStatus.ACTIVE &&
               (expiresAt == null || expiresAt.isAfter(now) || isInGracePeriod());
    }

    public boolean isExpired() {
        LocalDateTime now = LocalDateTime.now();
        return expiresAt != null && expiresAt.isBefore(now) && !isInGracePeriod();
    }

    public boolean isInGracePeriod() {
        LocalDateTime now = LocalDateTime.now();
        return gracePeriodEndsAt != null &&
               gracePeriodEndsAt.isAfter(now) &&
               expiresAt != null &&
               expiresAt.isBefore(now);
    }

    public boolean isTrialActive() {
        LocalDateTime now = LocalDateTime.now();
        return isTrial &&
               trialEndsAt != null &&
               trialEndsAt.isAfter(now);
    }

    public boolean isNearExpiry(int daysThreshold) {
        if (expiresAt == null) return false;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threshold = expiresAt.minusDays(daysThreshold);
        return now.isAfter(threshold) && now.isBefore(expiresAt);
    }

    public boolean needsRenewalReminder(int daysThreshold) {
        if (nextBillingAt == null || !autoRenewal || status != SubscriptionStatus.ACTIVE) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reminderDate = nextBillingAt.minusDays(daysThreshold);
        return now.isAfter(reminderDate) || now.isEqual(reminderDate);
    }

    public boolean canAccessContent() {
        return isActive() || isInGracePeriod();
    }

    public int getRemainingDays() {
        if (expiresAt == null) return -1;  // Lifetime subscription
        LocalDateTime now = LocalDateTime.now();
        return (int) java.time.Duration.between(now, expiresAt).toDays();
    }

    public boolean canRenew() {
        // Check if plan allows more renewals
        if (plan == null || plan.getMaxRenewalCycles() == null) {
            return true;  // Unlimited renewals
        }
        return renewalCount < plan.getMaxRenewalCycles();
    }

    public void markAsCancelled(String reason) {
        this.status = SubscriptionStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
        this.autoRenewal = false;
        this.cancellationReason = reason;
    }

    public void startTrial() {
        if (plan != null && plan.getTrialDays() != null && plan.getTrialDays() > 0) {
            this.isTrial = true;
            this.trialStartedAt = LocalDateTime.now();
            this.trialEndsAt = trialStartedAt.plusDays(plan.getTrialDays());
        }
    }

    public void endTrial() {
        this.isTrial = false;
        this.trialEndsAt = LocalDateTime.now();
    }

    public void extendSubscription(int days) {
        LocalDateTime newExpiresAt = expiresAt != null ?
            expiresAt.plusDays(days) :
            LocalDateTime.now().plusDays(days);
        this.expiresAt = newExpiresAt;
        this.renewalCount++;

        if (autoRenewal) {
            this.nextBillingAt = newExpiresAt.minusDays(7);
        }
    }
}