package com.dathihi.payment.dto;

import lombok.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "Payment method is required")
    private String paymentMethodId;

    @NotNull(message = "Payment gateway is required")
    private Payment.PaymentGateway gateway;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @DecimalMax(value = "999999.99", message = "Amount must be less than 999999.99")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be 3 characters")
    private String currency;

    @NotNull(message = "Payment type is required")
    private Payment.PaymentType paymentType;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    private String referenceId;

    private String referenceType;

    // User billing information for new payment methods
    private BillingInfo billingInfo;

    // Return URLs for web payments
    private String returnUrl;
    private String cancelUrl;

    // Customer information
    private CustomerInfo customerInfo;

    // Additional metadata
    private String metadata;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BillingInfo {
        private String name;
        private String email;
        private String phone;
        private String address;
        private String city;
        private String postalCode;
        private String country;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerInfo {
        private String customerId;
        private String email;
        private String name;
        private String phone;
        private String ipAddress;
        private String userAgent;
    }
}