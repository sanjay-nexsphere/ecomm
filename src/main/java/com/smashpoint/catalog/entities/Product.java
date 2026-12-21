package com.smashpoint.catalog.entities;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_product_slug", columnList = "slug"),
        @Index(name = "idx_product_category", columnList = "category_id"),
        @Index(name = "idx_product_active", columnList = "active")
})
@Getter
@Setter
@NoArgsConstructor
public class Product extends BaseEntity {

    /** "SELF" for own inventory. Kept from day one to ease a later marketplace. */
    @Column(nullable = false, length = 60)
    private String sellerId = "SELF";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(nullable = false, length = 120)
    private String brand;

    @Column(columnDefinition = "text", length = 8000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "product_highlights", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "highlight", length = 300)
    private List<String> highlights = new ArrayList<>();

    /** Storage keys (not full URLs); resolved to CDN URLs when exposed by the API. */
    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 1000)
    private List<String> images = new ArrayList<>();

    /** Storage keys for product videos; resolved to CDN URLs when exposed by the API. */
    @ElementCollection
    @CollectionTable(name = "product_videos", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "video_url", length = 1000)
    private List<String> videos = new ArrayList<>();

    @Column(length = 1000)
    private String primaryImageUrl;

    @Column(length = 80)
    private String countryOfOrigin = "India";

    @Column(length = 20)
    private String hsnCode;

    private Integer taxRateOverride;
    private Integer returnWindowDaysOverride;
    private Integer warrantyMonthsOverride;

    @Column(length = 60)
    private String netQuantity;

    @Column(length = 300)
    private String packagedBy;

    @Column(length = 300)
    private String marketedBy;

    @Column(length = 250)
    private String consumerCare;

    @Column(length = 500)
    private String bisNote;

    private boolean bisCertified;
    private boolean active = true;
    private boolean featured;
    private boolean bestSeller;

    private long minPrice;
    private long maxPrice;
    private long maxMrp;
    private int totalStock;

    @Column(precision = 3, scale = 2)
    private BigDecimal avgRating = BigDecimal.ZERO;

    private int reviewCount;
    private int totalSold;

    @Column(length = 200)
    private String metaTitle;

    @Column(length = 500)
    private String metaDescription;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductAttributeValue> attributeValues = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductVariant> variants = new ArrayList<>();

    public int effectiveTaxRate() {
        return taxRateOverride != null ? taxRateOverride : category.effectiveTaxRate();
    }

    public int effectiveReturnWindow() {
        return returnWindowDaysOverride != null ? returnWindowDaysOverride : category.getReturnWindowDays();
    }

    public int effectiveWarrantyMonths() {
        return warrantyMonthsOverride != null ? warrantyMonthsOverride : category.getWarrantyMonths();
    }

    public long availableStock() {
        return variants.stream()
                .filter(ProductVariant::isActive)
                .mapToLong(v -> Math.max(v.getAvailableStock(), 0))
                .sum();
    }
}
