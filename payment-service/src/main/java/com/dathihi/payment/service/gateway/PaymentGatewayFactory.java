package com.dathihi.payment.service.gateway;

import com.dathihi.payment.entity.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentGatewayFactory {

    @Value("${payment.gateways.stripe.enabled:false}")
    private boolean stripeEnabled;

    @Value("${payment.gateways.vn-pay.enabled:false}")
    private boolean vnPayEnabled;

    @Value("${payment.gateways.momo.enabled:false}")
    private boolean momoEnabled;

    @Value("${payment.gateways.paypal.enabled:false}")
    private boolean paypalEnabled;

    private final StripePaymentService stripePaymentService;
    private final VNPayPaymentService vnPayPaymentService;
    private final List<PaymentGatewayService> gatewayServices;

    public PaymentGatewayFactory(StripePaymentService stripePaymentService,
                               VNPayPaymentService vnPayPaymentService) {
        this.stripePaymentService = stripePaymentService;
        this.vnPayPaymentService = vnPayPaymentService;
        this.gatewayServices = Arrays.asList(stripePaymentService, vnPayPaymentService);
    }

    /**
     * Get payment gateway service by type
     */
    public PaymentGatewayService getGatewayService(Payment.PaymentGateway gatewayType) {
        return switch (gatewayType) {
            case STRIPE -> getStripeService();
            case VNPAY -> getVNPayService();
            case MOMO -> getMoMoService(); // To be implemented
            case PAYPAL -> getPayPalService(); // To be implemented
            default -> throw new IllegalArgumentException("Unsupported payment gateway: " + gatewayType);
        };
    }

    /**
     * Get default gateway service
     */
    public PaymentGatewayService getDefaultGateway() {
        // Priority: Stripe > VNPay > MoMo > PayPal
        if (stripeEnabled && stripePaymentService.isGatewayAvailable()) {
            return stripePaymentService;
        }
        if (vnPayEnabled && vnPayPaymentService.isGatewayAvailable()) {
            return vnPayPaymentService;
        }
        // Fallback to first available gateway
        return gatewayServices.stream()
                .filter(PaymentGatewayService::isGatewayAvailable)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No payment gateway available"));
    }

    /**
     * Get all available gateways
     */
    public List<PaymentGatewayService.PaymentGatewayInfo> getAvailableGateways() {
        return gatewayServices.stream()
                .filter(PaymentGatewayService::isGatewayAvailable)
                .map(PaymentGatewayService::getGatewayInfo)
                .sorted(Comparator.comparing(PaymentGatewayService.PaymentGatewayInfo::displayName))
                .toList();
    }

    /**
     * Get gateway service by payment method ID
     */
    public PaymentGatewayService getGatewayByPaymentMethodId(String paymentMethodId) {
        // This would require database lookup to determine which gateway owns the payment method
        // For now, we'll determine based on payment method ID pattern
        if (paymentMethodId.startsWith("pm_")) {
            return getStripeService(); // Stripe payment methods start with pm_
        } else if (paymentMethodId.startsWith("vnp_")) {
            return getVNPayService(); // VNPay payment methods start with vnp_
        }
        return getDefaultGateway();
    }

    /**
     * Get gateway by country and currency
     */
    public PaymentGatewayService getGatewayByRegion(String country, String currency) {
        // Vietnam -> VNPay priority
        if ("VN".equals(country) && vnPayEnabled) {
            return vnPayPaymentService;
        }

        // International -> Stripe priority
        if (stripeEnabled) {
            return stripePaymentService;
        }

        return getDefaultGateway();
    }

    /**
     * Check if specific gateway is enabled and available
     */
    public boolean isGatewayEnabled(Payment.PaymentGateway gateway) {
        return switch (gateway) {
            case STRIPE -> stripeEnabled && stripePaymentService.isGatewayAvailable();
            case VNPAY -> vnPayEnabled && vnPayPaymentService.isGatewayAvailable();
            case MOMO -> momoEnabled; // To be implemented
            case PAYPAL -> paypalEnabled; // To be implemented
            default -> false;
        };
    }

    private PaymentGatewayService getStripeService() {
        if (stripeEnabled) {
            return stripePaymentService;
        }
        throw new IllegalStateException("Stripe payment gateway is disabled");
    }

    private PaymentGatewayService getVNPayService() {
        if (vnPayEnabled) {
            return vnPayPaymentService;
        }
        throw new IllegalStateException("VNPay payment gateway is disabled");
    }

    private PaymentGatewayService getMoMoService() {
        // To be implemented when MoMo service is created
        throw new UnsupportedOperationException("MoMo payment gateway not yet implemented");
    }

    private PaymentGatewayService getPayPalService() {
        // To be implemented when PayPal service is created
        throw new UnsupportedOperationException("PayPal payment gateway not yet implemented");
    }

    /**
     * Get supported payment types by gateway
     */
    public Map<Payment.PaymentGateway, List<Payment.PaymentType>> getSupportedPaymentTypes() {
        Map<Payment.PaymentGateway, List<Payment.PaymentType>> supportedTypes = new HashMap<>();

        if (stripeEnabled) {
            supportedTypes.put(Payment.PaymentGateway.STRIPE, stripePaymentService.getSupportedPaymentTypes());
        }
        if (vnPayEnabled) {
            supportedTypes.put(Payment.PaymentGateway.VNPAY, vnPayPaymentService.getSupportedPaymentTypes());
        }

        return supportedTypes;
    }

    /**
     * Validate payment method compatibility with gateway
     */
    public boolean isPaymentMethodCompatible(Payment.PaymentGateway gateway,
                                            PaymentMethodRequest request) {
        return switch (gateway) {
            case STRIPE -> isCardCompatible(request.getMethodType());
            case VNPAY -> true; // VNPay supports most methods
            case MOMO -> isEWalletCompatible(request.getMethodType());
            case PAYPAL -> true; // PayPal supports most methods
            default -> false;
        };
    }

    private boolean isCardCompatible(PaymentMethod.PaymentMethodType methodType) {
        return methodType == PaymentMethod.PaymentMethodType.CREDIT_CARD ||
               methodType == PaymentMethod.PaymentMethodType.DEBIT_CARD;
    }

    private boolean isEWalletCompatible(PaymentMethod.PaymentMethodType methodType) {
        return methodType == PaymentMethod.PaymentMethodType.E_WALLET;
    }
}