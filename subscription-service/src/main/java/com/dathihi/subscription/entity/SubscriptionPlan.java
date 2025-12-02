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
import java.util.List;

@Entity
@Table(name = "subscription_plans")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String planCode;  // FREE, BASIC, PREMIUM, VIP

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer durationDays;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ElementCollection
    @CollectionTable(name = "subscription_plan_features",
                    joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "feature", length = 100)
    private List<String> features;

    @Column(name = "content_limit")
    private Integer contentLimit;  // -1 for unlimited

    @Column(name = "concurrent_devices")
    private Integer concurrentDevices;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_trial_available")
    private Boolean trialAvailable = false;

    @Column(name = "trial_days")
    private Integer trialDays = 0;

    @Column(name = "max_renewal_cycles")
    private Integer maxRenewalCycles = null;  // null for unlimited

    @Column(name = "is_popular")
    private Boolean isPopular = false;

    @Column(name = "display_order")
    private Integer displayOrder = 0;

    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (isActive == null) {
            isActive = true;
        }
        if (displayOrder == null) {
            displayOrder = 0;
        }
    }

    // Helper methods
    public boolean isFreePlan() {
        return "FREE".equalsIgnoreCase(planCode) || price.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean hasFeature(String feature) {
        return features != null && features.contains(feature);
    }

    public boolean isUnlimitedContent() {
        return contentLimit != null && contentLimit == -1;
    }

    public boolean isWithinContentLimit(Integer currentUsage) {
        return isUnlimitedContent() || currentUsage < contentLimit;
    }
}