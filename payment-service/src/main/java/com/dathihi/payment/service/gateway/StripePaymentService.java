package com.dathihi.payment.service.gateway;

import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.dto.PaymentMethodRequest;
import com.dathihi.payment.entity.Payment;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.*;
import com.stripe.param.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class StripePaymentService implements PaymentGatewayService {

    @Value("${payment.gateways.stripe.secret-key}")
    private String stripeSecretKey;

    @Value("${payment.gateways.stripe.publishable-key}")
    private String stripePublishableKey;

    @Value("${payment.gateways.stripe.webhook-secret}")
    private String webhookSecret;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    @Override
    public PaymentResponse processPayment(PaymentRequest request) {
        try {
            log.info("Processing Stripe payment for amount: {} {}", request.getAmount(), request.getCurrency());

            // Create payment intent
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(request.getAmount().multiply(BigDecimal.valueOf(100)).longValue()) // Stripe uses cents
                    .setCurrency(request.getCurrency().toLowerCase())
                    .setPaymentMethod(request.getPaymentMethodId())
                    .setConfirmationToken(request.getMetadata())
                    .setDescription(request.getDescription())
                    .setConfirmationMethod(PaymentIntentCreateParams.ConfirmationMethod.MANUAL)
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .putAllMetadata(createMetadata(request))
                    .setReturnUrl(request.getReturnUrl())
                    .build();

            PaymentIntent paymentIntent = PaymentIntent.create(params);

            if (paymentIntent.getStatus() == PaymentIntent.Status.REQUIRES_ACTION) {
                return PaymentResponse.builder()
                        .transactionId(generateTransactionId())
                        .status(Payment.PaymentStatus.PENDING)
                        .clientSecret(paymentIntent.getClientSecret())
                        .paymentUrl(paymentIntent.getNextAction().getRedirectToUrl().getUrl())
                        .build();
            } else if (paymentIntent.getStatus() == PaymentIntent.Status.SUCCEEDED) {
                return PaymentResponse.builder()
                        .transactionId(generateTransactionId())
                        .gatewayTransactionId(paymentIntent.getId())
                        .amount(BigDecimal.valueOf(paymentIntent.getAmount()).divide(BigDecimal.valueOf(100)))
                        .currency(paymentIntent.getCurrency().toUpperCase())
                        .status(Payment.PaymentStatus.COMPLETED)
                        .build();
            } else {
                return PaymentResponse.failedPayment(null, "Payment requires additional action: " + paymentIntent.getStatus());
            }

        } catch (StripeException e) {
            log.error("Stripe payment processing failed", e);
            return PaymentResponse.failedPayment(null, "Stripe error: " + e.getMessage());
        }
    }

    @Override
    public PaymentResponse verifyPayment(String gatewayTransactionId) {
        try {
            log.info("Verifying Stripe payment: {}", gatewayTransactionId);

            PaymentIntent paymentIntent = PaymentIntent.retrieve(gatewayTransactionId);

            return PaymentResponse.builder()
                    .gatewayTransactionId(paymentIntent.getId())
                    .amount(BigDecimal.valueOf(paymentIntent.getAmount()).divide(BigDecimal.valueOf(100)))
                    .currency(paymentIntent.getCurrency().toUpperCase())
                    .status(convertStripeStatus(paymentIntent.getStatus()))
                    .build();

        } catch (StripeException e) {
            log.error("Stripe payment verification failed", e);
            return PaymentResponse.failedPayment(null, "Verification failed: " + e.getMessage());
        }
    }

    @Override
    public PaymentResponse processRefund(Long paymentId, BigDecimal refundAmount, String reason) {
        try {
            log.info("Processing Stripe refund for payment: {}, amount: {}", paymentId, refundAmount);

            // Get original payment transaction
            Payment originalPayment = findPaymentById(paymentId);
            if (originalPayment == null) {
                return PaymentResponse.failedPayment(paymentId, "Original payment not found");
            }

            RefundCreateParams params = RefundCreateParams.builder()
                    .setPaymentIntent(originalPayment.getGatewayTransactionId())
                    .setAmount(refundAmount.multiply(BigDecimal.valueOf(100)).longValue())
                    .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
                    .setMetadata(Map.of("internal_payment_id", paymentId.toString(), "reason", reason))
                    .build();

            Refund refund = Refund.create(params);

            return PaymentResponse.builder()
                    .paymentId(paymentId)
                    .refundAmount(BigDecimal.valueOf(refund.getAmount()).divide(BigDecimal.valueOf(100)))
                    .refundStatus(refund.getStatus() == Refund.Status.SUCCEEDED ?
                            Payment.RefundStatus.COMPLETED : Payment.RefundStatus.FAILED)
                    .refundedAt(refund.getCreated().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime())
                    .build();

        } catch (StripeException e) {
            log.error("Stripe refund processing failed", e);
            return PaymentResponse.failedPayment(paymentId, "Refund failed: " + e.getMessage());
        }
    }

    @Override
    public String createPaymentMethod(PaymentMethodRequest request, String userId) {
        try {
            log.info("Creating Stripe payment method for user: {}", userId);

            if (request.getCardInfo() != null) {
                PaymentMethodCreateParams params = PaymentMethodCreateParams.builder()
                        .setType(PaymentMethodCreateParams.Type.CARD)
                        .setCard(PaymentMethodCreateParams.Card.builder()
                                .setNumber(request.getCardInfo().getCardNumber())
                                .setExpMonth(Long.parseLong(request.getCardInfo().getExpiryMonth()))
                                .setExpYear(Long.parseLong(request.getCardInfo().getExpiryYear()))
                                .setCvc(request.getCardInfo().getCvv())
                                .build())
                        .setBillingDetails(PaymentMethodCreateParams.BillingDetails.builder()
                                .setName(request.getCardInfo().getCardHolderName())
                                .setEmail(userId + "@bookhihi.vn") // Use user ID as email for now
                                .build())
                        .setMetadata(Map.of("user_id", userId))
                        .build();

                com.stripe.model.PaymentMethod paymentMethod = com.stripe.model.PaymentMethod.create(params);
                return paymentMethod.getId();
            }

            throw new IllegalArgumentException("Unsupported payment method type for Stripe");
        } catch (StripeException e) {
            log.error("Stripe payment method creation failed", e);
            throw new RuntimeException("Failed to create payment method: " + e.getMessage());
        }
    }

    @Override
    public boolean deletePaymentMethod(String gatewayMethodId, String userId) {
        try {
            log.info("Deleting Stripe payment method: {} for user: {}", gatewayMethodId, userId);

            com.stripe.model.PaymentMethod paymentMethod = com.stripe.model.PaymentMethod.retrieve(gatewayMethodId);

            // Verify the payment method belongs to the user
            if (paymentMethod.getMetadata() != null &&
                userId.equals(paymentMethod.getMetadata().get("user_id"))) {
                com.stripe.model.PaymentMethod paymentMethodToDelete =
                    com.stripe.model.PaymentMethod.retrieve(gatewayMethodId);
                paymentMethodToDelete.detach();
                return true;
            }

            return false;
        } catch (StripeException e) {
            log.error("Stripe payment method deletion failed", e);
            return false;
        }
    }

    @Override
    public PaymentResponse handleWebhook(String payload, String signature) {
        try {
            Event event = Webhook.constructEvent(payload, signature, webhookSecret);

            switch (event.getType()) {
                case "payment_intent.succeeded":
                    PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer().getObject().get();
                    return handlePaymentSuccess(paymentIntent);

                case "payment_intent.payment_failed":
                    PaymentIntent failedPayment = (PaymentIntent) event.getDataObjectDeserializer().getObject().get();
                    return handlePaymentFailure(failedPayment);

                case "payment_intent.requires_action":
                    PaymentIntent actionRequired = (PaymentIntent) event.getDataObjectDeserializer().getObject().get();
                    return handlePaymentRequiresAction(actionRequired);

                default:
                    log.info("Unhandled Stripe webhook event: {}", event.getType());
                    return null;
            }
        } catch (StripeException e) {
            log.error("Stripe webhook processing failed", e);
            return PaymentResponse.failedPayment(null, "Webhook processing failed: " + e.getMessage());
        }
    }

    @Override
    public List<Payment.PaymentType> getSupportedPaymentTypes() {
        return Arrays.asList(
            Payment.PaymentType.ONE_TIME_PAYMENT,
            Payment.PaymentType.SUBSCRIPTION_PAYMENT,
            Payment.PaymentType.REFUND
        );
    }

    @Override
    public boolean isGatewayAvailable() {
        try {
            // Simple ping to Stripe API
            Account account = Account.retrieve();
            return account != null && "active".equals(account.getChargesEnabled().toString());
        } catch (Exception e) {
            log.warn("Stripe gateway availability check failed", e);
            return false;
        }
    }

    @Override
    public GatewayInfo getGatewayInfo() {
        return new GatewayInfo(
                "STRIPE",
                "Stripe",
                "2024-01-01",
                Arrays.asList("credit_card", "debit_card"),
                Arrays.asList("USD", "EUR", "VND"),
                "/api/v1/gateways/stripe/logo.png",
                isGatewayAvailable()
        );
    }

    @Override
    public Page<Payment> getTransactionHistory(String userId, Pageable pageable) {
        // Implementation would query payment repository
        return null; // To be implemented
    }

    // Private helper methods
    private Payment.PaymentStatus convertStripeStatus(PaymentIntent.Status status) {
        switch (status) {
            case REQUIRES_PAYMENT_METHOD:
            case REQUIRES_CONFIRMATION:
            case REQUIRES_ACTION:
                return Payment.PaymentStatus.PENDING;
            case PROCESSING:
                return Payment.PaymentStatus.PROCESSING;
            case SUCCEEDED:
                return Payment.PaymentStatus.COMPLETED;
            case CANCELED:
                return Payment.PaymentStatus.CANCELLED;
            default:
                return Payment.PaymentStatus.FAILED;
        }
    }

    private Map<String, String> createMetadata(PaymentRequest request) {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("user_id", "current_user"); // Would get from security context
        metadata.put("payment_type", request.getPaymentType().name());
        metadata.put("description", request.getDescription());
        if (request.getReferenceId() != null) {
            metadata.put("reference_id", request.getReferenceId());
        }
        if (request.getReferenceType() != null) {
            metadata.put("reference_type", request.getReferenceType());
        }
        return metadata;
    }

    private PaymentResponse handlePaymentSuccess(PaymentIntent paymentIntent) {
        return PaymentResponse.builder()
                .gatewayTransactionId(paymentIntent.getId())
                .amount(BigDecimal.valueOf(paymentIntent.getAmount()).divide(BigDecimal.valueOf(100)))
                .currency(paymentIntent.getCurrency().toUpperCase())
                .status(Payment.PaymentStatus.COMPLETED)
                .build();
    }

    private PaymentResponse handlePaymentFailure(PaymentIntent paymentIntent) {
        return PaymentResponse.builder()
                .gatewayTransactionId(paymentIntent.getId())
                .status(Payment.PaymentStatus.FAILED)
                .failureReason(paymentIntent.getLastPaymentError() != null ?
                        paymentIntent.getLastPaymentError().getMessage() : "Payment failed")
                .build();
    }

    private PaymentResponse handlePaymentRequiresAction(PaymentIntent paymentIntent) {
        return PaymentResponse.builder()
                .gatewayTransactionId(paymentIntent.getId())
                .clientSecret(paymentIntent.getClientSecret())
                .status(Payment.PaymentStatus.PENDING)
                .build();
    }

    private Payment findPaymentById(Long paymentId) {
        // Implementation would query payment repository
        return null; // To be implemented
    }

    private String generateTransactionId() {
        return "stripe_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
    }
}