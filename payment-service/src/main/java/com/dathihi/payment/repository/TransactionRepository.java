package com.dathihi.payment.repository;

import com.dathihi.payment.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Find transactions by user
    Page<Transaction> findByTransactionIdContainingOrderByCreatedAtDesc(String searchTerm, Pageable pageable);

    // Find transactions by payment
    List<Transaction> findByPaymentIdOrderByCreatedAtDesc(Long paymentId);

    // Find transactions by type and status
    List<Transaction> findByTransactionTypeAndStatusOrderByCreatedAtDesc(Transaction.TransactionType type, Transaction.TransactionStatus status);

    // Find transactions by transaction ID
    Optional<Transaction> findByTransactionId(String transactionId);

    // Get total gateway fees by date range
    @Query("SELECT SUM(t.gatewayFee) FROM Transaction t WHERE t.transactionType = :type AND t.status = :status AND t.createdAt BETWEEN :startDate AND :endDate")
    BigDecimal getTotalGatewayFeesByDateRange(@Param("type") Transaction.TransactionType type,
                                             @Param("status") Transaction.TransactionStatus status,
                                             @Param("startDate") LocalDateTime startDate,
                                             @Param("endDate") LocalDateTime endDate);

    // Get total platform revenue
    @Query("SELECT SUM(t.platformFee) FROM Transaction t WHERE t.transactionType = :type AND t.status = :status AND t.createdAt BETWEEN :startDate AND :endDate")
    BigDecimal getTotalPlatformRevenueByDateRange(@Param("type") Transaction.TransactionType type,
                                              @Param("status") Transaction.TransactionStatus status,
                                              @Param("startDate") LocalDateTime startDate,
                                              @Param("endDate") LocalDateTime endDate);

    // Count transactions by type
    Long countByTransactionTypeAndStatus(Transaction.TransactionType type, Transaction.TransactionStatus status);

    // Get recent transactions for analytics
    @Query("SELECT t FROM Transaction t WHERE t.createdAt >= :since ORDER BY t.createdAt DESC")
    List<Transaction> findTransactionsSince(@Param("since") LocalDateTime since);

    // Find failed transactions
    List<Transaction> findByStatusAndFailureReasonIsNotNull(Transaction.TransactionStatus status);
}