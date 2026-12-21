package com.smashpoint.marketing.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.controller.*;
import com.smashpoint.marketing.repository.*;
import com.smashpoint.marketing.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "coupons", indexes = @Index(name = "idx_coupon_code", columnList = "code"))
@Getter
@Setter
@NoArgsConstructor
public class Coupon extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DiscountType type;

    /** Percent for PERCENT, paise for FLAT, ignored for FREE_SHIPPING. */
    @Column(name = "discount_value")
    private long value;

    /** Cap in paise for percentage coupons. Zero means no cap. */
    private long maxDiscount;

    private long minOrderValue;
    private Instant startsAt;
    private Instant endsAt;
    private boolean active = true;
    private Integer usageLimit;
    private int usageCount;
    private Integer perCustomerLimit = 1;
    private boolean firstOrderOnly;
    private boolean publicOffer;
    private boolean freeShipping;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "coupon_category_ids", joinColumns = @JoinColumn(name = "coupon_id"))
    @Column(name = "category_id")
    private List<Long> categoryIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "coupon_product_ids", joinColumns = @JoinColumn(name = "coupon_id"))
    @Column(name = "product_id")
    private List<Long> productIds = new ArrayList<>();

    @Column(length = 1000)
    private String terms;

    public boolean isLive(Instant now) {
        return active
                && (startsAt == null || !now.isBefore(startsAt))
                && (endsAt == null || !now.isAfter(endsAt))
                && (usageLimit == null || usageLimit <= 0 || usageCount < usageLimit);
    }

}
