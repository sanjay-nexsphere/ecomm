package com.smashpoint.catalog.repository;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.entities.Status;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.service.*;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleScheduleRepository extends JpaRepository<SaleSchedule, Long> {

    List<SaleSchedule> findByStatusAndStartsAtLessThanEqual(Status status, Instant now);

    List<SaleSchedule> findByStatusAndEndsAtLessThanEqual(Status status, Instant now);

    List<SaleSchedule> findByVariantIdOrderByCreatedAtDesc(Long variantId);

    List<SaleSchedule> findByVariantIdAndStatus(Long variantId, Status status);
}
