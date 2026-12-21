package com.smashpoint.home.service.impl;

import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.ProductQuery;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.home.beans.*;
import com.smashpoint.home.beans.HomeResponse;
import com.smashpoint.home.beans.HomeShelf;
import com.smashpoint.home.beans.HomeStats;
import com.smashpoint.home.controller.*;
import com.smashpoint.home.service.*;
import com.smashpoint.home.service.HomeService;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.repository.ReviewRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HomeServiceImpl implements HomeService {

    private final CatalogService catalogService;
    private final ContentService contentService;
    private final CouponService couponService;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public HomeResponse home() {
        StoreSettings settings = contentService.settings();
        List<CategorySummary> categories = catalogService.categories();
        List<ProductSummary> featured = catalogService.featured(8);
        List<ProductSummary> bestSellers = catalogService.bestSellers(8);
        List<ProductSummary> newArrivals = catalogService.newArrivals(8);

        ProductQuery dealsQuery = new ProductQuery(null, null, List.of(),
                List.of(), null, null, java.util.Map.of(), "newest", false, 0, 24, false);
        List<ProductSummary> deals = catalogService.products(dealsQuery).content().stream()
                .filter(p -> p.discountPercent() > 0)
                .sorted(Comparator.comparingInt(ProductSummary::discountPercent).reversed())
                .limit(8).toList();
        if (deals.isEmpty()) {
            deals = featured;
        }

        List<HomeShelf> shelves = new ArrayList<>();
        for (CategorySummary category : categories) {
            List<ProductSummary> products =
                    catalogService.summariesByCategory(category.id(), 4);
            if (!products.isEmpty()) {
                shelves.add(new HomeShelf(category, products));
            }
        }

        HomeStats stats = new HomeStats(
                categories.stream().mapToLong(CategorySummary::productCount).sum(),
                reviewRepository.countByStatus(ReviewStatus.APPROVED),
                userRepository.countActive(),
                orderRepository.countByStatus(OrderStatus.DELIVERED),
                CatalogService.DELIVERY_NOTE,
                settings.getDefaultReturnWindowDays() + "-day easy returns on eligible gear");

        List<String> trustPoints = List.of(
                "100% genuine products with brand warranty",
                "Free delivery over Rs. " + settings.getFreeShippingThreshold() / 100,
                settings.getDefaultReturnWindowDays() + "-day easy returns",
                "UPI, cards, netbanking, wallets and COD",
                "GST invoice on every order",
                "Grievance officer and 48-hour complaint acknowledgement");

        return new HomeResponse(contentService.publicSettings(), contentService.activeBanners(),
                categories, featured, bestSellers, newArrivals, deals, shelves,
                couponService.publicOffers(), stats, trustPoints);
    }
}
