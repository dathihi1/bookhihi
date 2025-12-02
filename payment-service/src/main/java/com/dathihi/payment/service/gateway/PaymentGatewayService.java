package com.dathihi.payment.service.gateway;

import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PaymentGatewayService {

    /**
     * Process a payment through this gateway
     */
    PaymentResponse processPayment(PaymentRequest request);

    /**
     * Verify a payment status from the gateway
     */
    PaymentResponse verifyPayment(String gatewayTransactionId);

    /**
     * Process a refund through this gateway
     */
    PaymentResponse processRefund(Long paymentId, java.math.BigDecimal refundAmount, String reason);

    /**
     * Create a payment method in the gateway
     */
    String createPaymentMethod(com.dathihi.payment.dto.PaymentMethodRequest request, String userId);

    /**
     * Delete a payment method from the gateway
     */
    boolean deletePaymentMethod(String gatewayMethodId, String userId);

    /**
     * Handle webhook from the gateway
     */
    PaymentResponse handleWebhook(String payload, String signature);

    /**
     * Get supported payment types
     */
    List<Payment.PaymentType> getSupportedPaymentTypes();

    /**
     * Check if gateway is available
     */
    boolean isGatewayAvailable();

    /**
     * Get gateway information
     */
    GatewayInfo getGatewayInfo();

    /**
     * Get transaction history
     */
    Page<Payment> getTransactionHistory(String userId, Pageable pageable);

    /**
     * Gateway specific metadata
     */
    record GatewayInfo(
        String name,
        String displayName,
        String version,
        List<String> supportedMethods,
        List<String> supportedCurrencies,
        String logoUrl,
        boolean isActive
    ) {}
}