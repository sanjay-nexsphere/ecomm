package com.smashpoint.payment.repository;

import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.entities.RefundStatus;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    Optional<Refund> findByIdempotencyKey(String idempotencyKey);

    Optional<Refund> findByProviderRefundId(String providerRefundId);

    @Query("select r from Refund r join fetch r.order o where (:status is null or r.status = :status) " +
            "and (:from is null or r.createdAt >= :from) and (:to is null or r.createdAt <= :to) " +
            "order by r.createdAt desc")
    List<Refund> search(@Param("status") RefundStatus status, @Param("from") Instant from,
                        @Param("to") Instant to);

    @Query("select coalesce(sum(r.amount), 0) from Refund r where r.status = 'COMPLETED' " +
            "and (:from is null or r.createdAt >= :from) and (:to is null or r.createdAt <= :to)")
    long completedTotal(@Param("from") Instant from, @Param("to") Instant to);
}
