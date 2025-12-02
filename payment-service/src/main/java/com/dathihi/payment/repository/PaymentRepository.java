package com.dathihi.payment.repository;

import com.dathihi.payment.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Find payments by user
    Page<Payment> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    // Find payments by user and status
    List<Payment> findByUserIdAndStatus(String userId, Payment.PaymentStatus status);

    // Find payments by gateway transaction ID
    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    // Find payments by user and payment type
    Page<Payment> findByUserIdAndPaymentTypeOrderByCreatedAtDesc(String userId, Payment.PaymentType paymentType, Pageable pageable);

    // Count payments by status
    Long countByStatus(Payment.PaymentStatus status);

    // Count payments by user and status
    Long countByUserIdAndStatus(String userId, Payment.PaymentStatus status);

    // Get total revenue by date range
    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = :status AND p.createdAt BETWEEN :startDate AND :endDate")
    BigDecimal getTotalRevenueByDateRange(@Param("status") Payment.PaymentStatus status,
                                       @Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);

    // Get user spending by date range
    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.userId = :userId AND p.status = :status AND p.createdAt BETWEEN :startDate AND :endDate")
    BigDecimal getUserSpendingByDateRange(@Param("userId") String userId,
                                       @Param("status") Payment.PaymentStatus status,
                                       @Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);

    // Find recently completed payments
    List<Payment> findTop10ByStatusOrderByCreatedAtDesc(Payment.PaymentStatus status);

    // Get payments by gateway
    List<Payment> findByGatewayAndStatusOrderByCreatedAtDesc(Payment.PaymentGateway gateway, Payment.PaymentStatus status);

    // Search payments by description
    @Query("SELECT p FROM Payment p WHERE p.userId = :userId AND LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')) ORDER BY p.createdAt DESC")
    Page<Payment> searchPayments(String userId, String query, Pageable pageable);

    // Get refund statistics
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.refundStatus = :refundStatus")
    Long countRefundsByStatus(@Param("refundStatus") Payment.RefundStatus refundStatus);

    // Get payments needing processing
    List<Payment> findByStatusAndProcessedAtIsNull(Payment.PaymentStatus status);
}