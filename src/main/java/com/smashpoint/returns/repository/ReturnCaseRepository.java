package com.smashpoint.returns.repository;

import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.controller.*;
import com.smashpoint.returns.entities.*;
import com.smashpoint.returns.entities.ReturnCase;
import com.smashpoint.returns.entities.ReturnStatus;
import com.smashpoint.returns.service.*;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnCaseRepository extends JpaRepository<ReturnCase, Long> {

    Optional<ReturnCase> findByReturnNumber(String returnNumber);

    Optional<ReturnCase> findByReturnNumberAndUserId(String returnNumber, Long userId);

    List<ReturnCase> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ReturnCase> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<ReturnCase> findByCreatedAtBetween(Instant from, Instant to);

    @Query("select coalesce(sum(r.quantity), 0) from ReturnCase r where r.orderItem.id = :itemId " +
            "and r.status in ('REQUESTED','APPROVED','RECEIVED')")
    long openQuantityForItem(@Param("itemId") Long itemId);

    @Query("select count(r) from ReturnCase r where r.order.id = :orderId " +
            "and r.status in ('REQUESTED','APPROVED','RECEIVED')")
    long openForOrder(@Param("orderId") Long orderId);

    long countByStatusIn(Collection<ReturnStatus> statuses);

    @Query("select r from ReturnCase r where (:status is null or r.status = :status) " +
            "and (:q is null or lower(r.returnNumber) like lower(concat('%', :q, '%')) " +
            "or lower(r.order.orderNumber) like lower(concat('%', :q, '%')) " +
            "or lower(r.user.email) like lower(concat('%', :q, '%')) " +
            "or r.user.phone like concat('%', :q, '%')) order by r.createdAt desc")
    Page<ReturnCase> adminSearch(@Param("status") ReturnStatus status, @Param("q") String q,
                                 Pageable pageable);
}
