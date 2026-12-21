package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductDetail(
            Long id, String slug, String name, String brand, String description,
            List<String> highlights, List<String> images, List<String> videos,
            String primaryImageUrl,
            CategoryRef category,
            List<AttributeDefinitionDto> attributeDefinitions,
            List<AttributeSpec> specifications,
            List<VariantView> variants,
            long minPrice, long maxPrice, long mrp, int discountPercent,
            BigDecimal avgRating, int reviewCount, int totalStock,
            String countryOfOrigin, String hsnCode, int taxRate, int returnWindowDays, int warrantyMonths,
            String returnPolicy, String sizeChart,
            String netQuantity, String packagedBy, String marketedBy, String consumerCare,
            String bisNote, boolean bisCertified,
            boolean active, boolean featured, boolean bestSeller,
            String metaTitle, String metaDescription,
            String deliveryNote, String sellerId, Instant createdAt, Instant updatedAt
    ) {
    }
