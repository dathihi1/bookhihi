package com.dathihi.subscription.repository;

import com.dathihi.subscription.entity.SubscriptionPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

    Optional<SubscriptionPlan> findByPlanCode(String planCode);

    List<SubscriptionPlan> findByIsActiveTrueOrderByDisplayOrder();

    List<SubscriptionPlan> findByIsActiveTrueAndIsPopularTrueOrderByDisplayOrder();

    boolean existsByPlanCode(String planCode);

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true ORDER BY sp.price ASC")
    List<SubscriptionPlan> findActivePlansByPrice();

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true AND sp.trialAvailable = true")
    List<SubscriptionPlan> findPlansWithTrialAvailable();

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true AND sp.price BETWEEN :minPrice AND :maxPrice ORDER BY sp.price")
    List<SubscriptionPlan> findPlansByPriceRange(@Param("minPrice") java.math.BigDecimal minPrice,
                                                @Param("maxPrice") java.math.BigDecimal maxPrice);

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true AND sp.durationDays = :durationDays ORDER BY sp.displayOrder")
    List<SubscriptionPlan> findPlansByDuration(@Param("durationDays") Integer durationDays);

    @Query("SELECT COUNT(sp) FROM SubscriptionPlan sp WHERE sp.isActive = true")
    long countActivePlans();

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true ORDER BY sp.displayOrder")
    Page<SubscriptionPlan> findActivePlans(Pageable pageable);

    @Query("SELECT sp FROM SubscriptionPlan sp WHERE sp.isActive = true AND (LOWER(sp.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(sp.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    List<SubscriptionPlan> searchActivePlans(@Param("searchTerm") String searchTerm);
}