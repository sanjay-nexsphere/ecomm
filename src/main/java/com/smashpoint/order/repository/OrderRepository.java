package com.smashpoint.order.repository;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.service.*;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    @Query("select o from Order o where o.user.id = :userId order by o.createdAt desc")
    Page<Order> findForCustomer(@Param("userId") Long userId, Pageable pageable);

    @Query("select o from Order o where (:status is null or o.status = :status) " +
            "and (:q is null or lower(o.orderNumber) like lower(concat('%', :q, '%')) " +
            "or lower(o.customerEmail) like lower(concat('%', :q, '%')) " +
            "or o.customerPhone like concat('%', :q, '%') " +
            "or lower(o.customerName) like lower(concat('%', :q, '%'))) " +
            "and (:from is null or o.createdAt >= :from) and (:to is null or o.createdAt <= :to) " +
            "order by o.createdAt desc")
    Page<Order> adminSearch(@Param("status") OrderStatus status, @Param("q") String q,
                            @Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("select o from Order o where o.status = 'PAYMENT_PENDING' and o.reservationExpiresAt < :now")
    List<Order> findExpiredPending(@Param("now") Instant now);

    long countByStatus(OrderStatus status);

    long countByUserId(Long userId);

    @Query("select count(o) from Order o where o.user.id = :userId and o.couponCode is not null " +
            "and upper(o.couponCode) = upper(:code) and o.status not in ('CANCELLED','FAILED')")
    long countCouponUse(@Param("userId") Long userId, @Param("code") String code);

    @Query("select coalesce(sum(o.total - o.refundedAmount), 0) from Order o where o.user.id = :userId " +
            "and o.status in ('CONFIRMED','PACKED','SHIPPED','DELIVERED','RETURN_REQUESTED','RETURNED')")
    long totalSpentByUser(@Param("userId") Long userId);

    @Query("select count(o) from Order o where o.user.id = :userId " +
            "and o.status not in ('CANCELLED','FAILED','PAYMENT_PENDING')")
    long countSuccessfulOrders(@Param("userId") Long userId);

    List<Order> findTop10ByOrderByCreatedAtDesc();

    List<Order> findTop50ByStatusOrderByCreatedAtDesc(OrderStatus status);

    @Query("select o from Order o where o.createdAt >= :from and o.createdAt < :to order by o.createdAt asc")
    List<Order> findBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select o from Order o where o.placedAt >= :from and o.placedAt < :to order by o.placedAt asc")
    List<Order> findPlacedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.status in " +
            "('CONFIRMED','PACKED','SHIPPED','DELIVERED','RETURN_REQUESTED','RETURNED') " +
            "and (:from is null or o.createdAt >= :from) and (:to is null or o.createdAt <= :to)")
    long revenue(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select count(o) from Order o where o.createdAt >= :from and o.createdAt < :to")
    long countPlacedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select count(o) from Order o where o.status = 'PAYMENT_PENDING' and o.createdAt >= :from")
    long countPendingSince(@Param("from") Instant from);

    @Query("select count(o) from Order o where o.status = 'DELIVERED' and o.createdAt >= :from")
    long countDeliveredSince(@Param("from") Instant from);
}
