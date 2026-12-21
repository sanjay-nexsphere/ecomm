package com.smashpoint.wishlist.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.controller.*;
import com.smashpoint.wishlist.repository.*;
import com.smashpoint.wishlist.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stock_alerts", indexes = @Index(name = "idx_stock_alert_variant", columnList = "variant_id"))
@Getter
@Setter
@NoArgsConstructor
public class StockAlert extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    private boolean notified;
    private Instant notifiedAt;

    @Column(length = 40)
    private String status = "WAITING";
}
