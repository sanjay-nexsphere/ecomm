package com.smashpoint.catalog.service.impl;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.beans.SaleScheduleView;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.PriceHistory;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.entities.Status;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.PriceHistoryRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.SaleScheduleRepository;
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.PricingService;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {

    private final PriceHistoryRepository priceHistoryRepository;
    private final ProductRepository productRepository;
    private final SaleScheduleRepository saleScheduleRepository;

    @Transactional
    public void recordChange(ProductVariant variant, long oldPrice, long oldMrp,
                             String changedBy, String reason) {
        if (oldPrice == variant.getPrice() && oldMrp == variant.getMrp()) {
            return;
        }
        priceHistoryRepository.save(PriceHistory.of(variant, oldPrice, oldMrp, variant.getPrice(),
                variant.getMrp(), changedBy, reason));
    }

    @Transactional
    public void recalculateProduct(Product product) {
        List<ProductVariant> active = product.getVariants().stream()
                .filter(ProductVariant::isActive).toList();
        long minPrice = active.stream().mapToLong(ProductVariant::getPrice).min().orElse(0);
        long maxPrice = active.stream().mapToLong(ProductVariant::getPrice).max().orElse(0);
        long maxMrp = active.stream().mapToLong(ProductVariant::getMrp).max().orElse(0);
        product.setMinPrice(minPrice);
        product.setMaxPrice(maxPrice);
        product.setMaxMrp(maxMrp);
        product.setTotalStock(active.stream()
                .mapToInt(v -> Math.max(v.getAvailableStock(), 0)).sum());
        productRepository.save(product);
    }

    @Transactional
    public void applySchedule(SaleSchedule schedule) {
        ProductVariant variant = schedule.getVariant();
        long oldPrice = variant.getPrice();
        long oldMrp = variant.getMrp();
        variant.setPrice(schedule.getSalePrice());
        schedule.setStatus(Status.APPLIED);
        saleScheduleRepository.save(schedule);
        priceHistoryRepository.save(PriceHistory.of(variant, oldPrice, oldMrp, variant.getPrice(),
                variant.getMrp(), schedule.getCreatedBy() == null ? "system" : schedule.getCreatedBy(),
                "Scheduled sale started"));
        recalculateProduct(variant.getProduct());
    }

    @Transactional
    public void endSchedule(SaleSchedule schedule) {
        ProductVariant variant = schedule.getVariant();
        long oldPrice = variant.getPrice();
        long oldMrp = variant.getMrp();
        variant.setPrice(variant.getBasePrice());
        schedule.setStatus(Status.ENDED);
        saleScheduleRepository.save(schedule);
        priceHistoryRepository.save(PriceHistory.of(variant, oldPrice, oldMrp, variant.getPrice(),
                variant.getMrp(), "system", "Scheduled sale ended"));
        recalculateProduct(variant.getProduct());
    }

    @Transactional
    public void cancelSchedule(SaleSchedule schedule, boolean restorePrice) {
        ProductVariant variant = schedule.getVariant();
        if (restorePrice && schedule.getStatus() == Status.APPLIED) {
            long oldPrice = variant.getPrice();
            long oldMrp = variant.getMrp();
            variant.setPrice(variant.getBasePrice());
            priceHistoryRepository.save(PriceHistory.of(variant, oldPrice, oldMrp, variant.getPrice(),
                    variant.getMrp(), "system", "Scheduled sale cancelled"));
            recalculateProduct(variant.getProduct());
        }
        schedule.setStatus(Status.CANCELLED);
        saleScheduleRepository.save(schedule);
    }

    @Transactional
    public void cancelPendingSchedules(ProductVariant variant) {
        List<SaleSchedule> schedules = saleScheduleRepository.findByVariantIdOrderByCreatedAtDesc(variant.getId());
        schedules.stream()
                .filter(s -> s.getStatus() == Status.SCHEDULED
                        || s.getStatus() == Status.APPLIED)
                .sorted(Comparator.comparing(SaleSchedule::getCreatedAt))
                .forEach(s -> cancelSchedule(s, true));
    }

    @Transactional
    public SaleScheduleView scheduleView(SaleSchedule schedule) {
        return new SaleScheduleView(schedule.getId(), schedule.getVariant().getId(),
                schedule.getVariant().getSku(), schedule.getSalePrice(), schedule.getStartsAt(),
                schedule.getEndsAt(), schedule.getStatus().name(), schedule.getCreatedAt());
    }
}
