package com.smashpoint.home.beans;

import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.ProductSummary;
import java.util.List;

public record HomeShelf(
            CategorySummary category,
            List<ProductSummary> products
    ) {
    }
