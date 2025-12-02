package com.dathihi.subscription.entity;

public enum SubscriptionStatus {
    // Active states
    ACTIVE("Active"),
    TRIAL("Trial"),

    // Inactive states
    CANCELLED("Cancelled"),
    EXPIRED("Expired"),
    SUSPENDED("Suspended"),

    // Special states
    PENDING("Pending"),      // Payment pending
    REFUNDED("Refunded"),
    PAST_DUE("Past Due"),     // Payment failed but in grace period

    // Administrative states
    DISABLED("Disabled"),    // Admin disabled
    COMPLETED("Completed");  // Fixed duration completed

    private final String displayName;

    SubscriptionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isActiveStatus() {
        return this == ACTIVE || this == TRIAL;
    }

    public boolean isExpiredStatus() {
        return this == EXPIRED || this == CANCELLED || this == DISABLED || this == COMPLETED;
    }

    public boolean requiresAttention() {
        return this == PAST_DUE || this == SUSPENDED || this == PENDING;
    }
}