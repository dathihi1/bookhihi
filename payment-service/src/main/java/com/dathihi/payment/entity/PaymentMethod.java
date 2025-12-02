package com.dathihi.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_methods")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "gateway", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private PaymentGateway gateway;

    @Column(name = "gateway_method_id", length = 100)
    private String gatewayMethodId;

    @Column(name = "method_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private PaymentMethodType methodType;

    @Column(name = "method_name", nullable = false, length = 100)
    private String methodName;

    @Column(name = "is_default", nullable = false)
    private Boolean isDefault;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "expiry_date")
    private LocalDateTime expiryDate;

    @Column(name = "last_four_digits", length = 4)
    private String lastFourDigits;

    @Column(name = "card_brand", length = 50)
    private String cardBrand;

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isDefault == null) {
            isDefault = false;
        }
        if (isActive == null) {
            isActive = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum PaymentGateway {
        STRIPE,
        VNPAY,
        MOMO,
        PAYPAL,
        ZALOPAY
    }

    public enum PaymentMethodType {
        CREDIT_CARD,
        DEBIT_CARD,
        BANK_ACCOUNT,
        E_WALLET,
        PAYPAL_ACCOUNT
    }
}