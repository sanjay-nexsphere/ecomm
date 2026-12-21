package com.smashpoint.catalog.jobs;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.entities.Status;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.SaleScheduleRepository;
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.PricingService;
import com.smashpoint.common.SlugUtils;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class SaleScheduleJob {

    private final SaleScheduleRepository saleScheduleRepository;
    private final PricingService pricingService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    @Transactional
    public void run() {
        Instant now = Instant.now();
        List<SaleSchedule> toApply = saleScheduleRepository
                .findByStatusAndStartsAtLessThanEqual(Status.SCHEDULED, now);
        for (SaleSchedule schedule : toApply) {
            if (schedule.getEndsAt().isBefore(now)) {
                schedule.setStatus(Status.ENDED);
                saleScheduleRepository.save(schedule);
                continue;
            }
            pricingService.applySchedule(schedule);
            log.info("Applied scheduled sale {} for SKU {}", schedule.getId(), schedule.getVariant().getSku());
        }
        List<SaleSchedule> toEnd = saleScheduleRepository
                .findByStatusAndEndsAtLessThanEqual(Status.APPLIED, now);
        for (SaleSchedule schedule : toEnd) {
            pricingService.endSchedule(schedule);
            log.info("Ended scheduled sale {} for SKU {}", schedule.getId(), schedule.getVariant().getSku());
        }
    }
}
