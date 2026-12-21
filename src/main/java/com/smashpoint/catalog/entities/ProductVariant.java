package com.smashpoint.catalog.entities;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "product_variants", indexes = {
        @Index(name = "idx_variant_sku", columnList = "sku"),
        @Index(name = "idx_variant_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @Column(nullable = false)
    private long mrp;

    @Column(nullable = false)
    private long price;

    /** Regular price restored when a scheduled sale ends. */
    @Column(nullable = false)
    private long basePrice;

    @Column(length = 1000)
    private String imageUrl;

    private Integer weightGrams;
    private boolean active = true;

    /** Denormalised for fast listing and oversell feedback; inventory remains the source of truth. */
    private int availableStock;

    @Column(length = 80)
    private String barcode;

    @OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VariantAttributeValue> optionValues = new ArrayList<>();

    public int discountPercent() {
        if (mrp <= 0 || price >= mrp) {
            return 0;
        }
        return (int) Math.round((mrp - price) * 100.0 / mrp);
    }
}
