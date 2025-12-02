package com.dathihi.payment.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentMethodRequest {

    @NotNull(message = "Payment gateway is required")
    private PaymentMethod.PaymentGateway gateway;

    private String gatewayMethodId; // For existing payment methods from gateway

    @NotNull(message = "Method type is required")
    private PaymentMethod.PaymentMethodType methodType;

    @NotBlank(message = "Method name is required")
    @Size(max = 100, message = "Method name must not exceed 100 characters")
    private String methodName;

    private Boolean isDefault;

    // Card information for credit/debit cards
    private CardInfo cardInfo;

    // Bank account information
    private BankAccountInfo bankAccountInfo;

    // E-wallet information
    private EWalletInfo eWalletInfo;

    private String metadata;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CardInfo {
        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "^\\d{13,19}$", message = "Invalid card number")
        private String cardNumber;

        @NotBlank(message = "Card holder name is required")
        @Size(max = 100, message = "Card holder name must not exceed 100 characters")
        private String cardHolderName;

        @NotBlank(message = "Expiry month is required")
        @Pattern(regexp = "^(0[1-9]|1[0-2])$", message = "Invalid expiry month")
        private String expiryMonth;

        @NotBlank(message = "Expiry year is required")
        @Pattern(regexp = "^\\d{4}$", message = "Invalid expiry year")
        private String expiryYear;

        @NotBlank(message = "CVV is required")
        @Pattern(regexp = "^\\d{3,4}$", message = "Invalid CVV")
        private String cvv;

        private String billingZip;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BankAccountInfo {
        @NotBlank(message = "Account holder name is required")
        private String accountHolderName;

        @NotBlank(message = "Account number is required")
        private String accountNumber;

        @NotBlank(message = "Bank name is required")
        private String bankName;

        @NotBlank(message = "Bank code is required")
        private String bankCode;

        private String branchName;
        private String routingNumber;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EWalletInfo {
        @NotBlank(message = "Phone number is required")
        private String phoneNumber;

        @NotBlank(message = "Provider is required")
        private String provider;

        private String providerAccountId;
        private String email;
    }
}