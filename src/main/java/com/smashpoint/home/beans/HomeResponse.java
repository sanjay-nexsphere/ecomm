package com.smashpoint.home.beans;

import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.content.beans.BannerView;
import com.smashpoint.content.beans.PublicSettings;
import com.smashpoint.marketing.beans.CouponView;
import java.util.List;

public record HomeResponse(
            PublicSettings settings,
            List<BannerView> banners,
            List<CategorySummary> categories,
            List<ProductSummary> featured,
            List<ProductSummary> bestSellers,
            List<ProductSummary> newArrivals,
            List<ProductSummary> deals,
            List<HomeShelf> shelves,
            List<CouponView> offers,
            HomeStats stats,
            List<String> trustPoints
    ) {
    }
