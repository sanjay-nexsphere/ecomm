package com.smashpoint.complaint.repository;

import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.entities.*;
import com.smashpoint.complaint.entities.Complaint;
import com.smashpoint.complaint.entities.ComplaintCategory;
import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import com.smashpoint.complaint.service.*;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Optional<Complaint> findByTicketNumber(String ticketNumber);

    List<Complaint> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByStatusIn(Collection<ComplaintStatus> statuses);

    long countByStatusInAndSlaDueAtBefore(Collection<ComplaintStatus> statuses, Instant now);

    long countByResolvedAtAfter(Instant since);

    @Query("select c.category, count(c) from Complaint c group by c.category")
    List<Object[]> countByCategory();

    @Query("select c.status, count(c) from Complaint c group by c.status")
    List<Object[]> countByStatus();

    @Query("select avg(timestampdiff(SECOND, c.createdAt, c.resolvedAt)) from Complaint c " +
            "where c.resolvedAt is not null")
    Double averageResolutionSeconds();

    @Query("select c from Complaint c where c.status in ('OPEN','ACKNOWLEDGED','IN_PROGRESS') " +
            "and c.slaDueAt < :now")
    List<Complaint> findAcknowledgementBreaches(@Param("now") Instant now);

    @Query("select c from Complaint c where c.status in ('OPEN','ACKNOWLEDGED','IN_PROGRESS','ESCALATED') " +
            "and c.resolutionDueAt < :now and c.escalationLevel < 2")
    List<Complaint> findResolutionBreaches(@Param("now") Instant now);

    @Query("select c from Complaint c where (:status is null or c.status = :status) " +
            "and (:category is null or c.category = :category) " +
            "and (:priority is null or c.priority = :priority) " +
            "and (:overdue = false or (c.slaDueAt < :now and c.status in " +
            "('OPEN','ACKNOWLEDGED','IN_PROGRESS','ESCALATED'))) " +
            "and (:q is null or lower(c.ticketNumber) like lower(concat('%', :q, '%')) " +
            "or lower(c.subject) like lower(concat('%', :q, '%')) " +
            "or lower(c.customerName) like lower(concat('%', :q, '%')) " +
            "or lower(c.contactEmail) like lower(concat('%', :q, '%')) " +
            "or c.contactPhone like concat('%', :q, '%') " +
            "or lower(c.orderNumber) like lower(concat('%', :q, '%'))) " +
            "order by c.createdAt desc")
    Page<Complaint> adminSearch(@Param("status") ComplaintStatus status,
                                @Param("category") ComplaintCategory category,
                                @Param("priority") ComplaintPriority priority,
                                @Param("overdue") boolean overdue,
                                @Param("now") Instant now,
                                @Param("q") String q, Pageable pageable);
}
