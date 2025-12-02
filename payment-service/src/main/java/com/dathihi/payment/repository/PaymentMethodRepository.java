package com.dathihi.payment.repository;

import com.dathihi.payment.entity.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, Long> {

    // Find payment methods by user
    List<PaymentMethod> findByUserIdOrderByCreatedAtDesc(String userId);

    // Find payment methods by user and gateway
    List<PaymentMethod> findByUserIdAndGateway(String userId, PaymentMethod.PaymentGateway gateway);

    // Find default payment method
    Optional<PaymentMethod> findByUserIdAndIsDefaultTrue(String userId);

    // Find payment method by gateway ID
    Optional<PaymentMethod> findByUserIdAndGatewayMethodId(String userId, String gatewayMethodId);

    // Count active payment methods for user
    Long countByUserIdAndIsActiveTrue(String userId);

    // Set all payment methods as non-default for user
    @Query("UPDATE PaymentMethod pm SET pm.isDefault = false WHERE pm.userId = :userId")
    void clearDefaultPaymentMethod(@Param("userId") String userId);

    // Find expired payment methods
    List<PaymentMethod> findByIsActiveTrueAndExpiryDateBefore(java.time.LocalDateTime now);

    // Find payment methods by type
    List<PaymentMethod> findByUserIdAndMethodType(String userId, PaymentMethod.PaymentMethodType methodType);
}