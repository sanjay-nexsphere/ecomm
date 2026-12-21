package com.smashpoint.catalog.service;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.beans.SaleScheduleView;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.PriceHistory;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.PriceHistoryRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.SaleScheduleRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface PricingService {

    public void recordChange(ProductVariant variant, long oldPrice, long oldMrp, String changedBy, String reason);

    public void recalculateProduct(Product product);

    public void applySchedule(SaleSchedule schedule);

    public void endSchedule(SaleSchedule schedule);

    public void cancelSchedule(SaleSchedule schedule, boolean restorePrice);

    public void cancelPendingSchedules(ProductVariant variant);

    public SaleScheduleView scheduleView(SaleSchedule schedule);
}
