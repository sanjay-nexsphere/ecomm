package com.smashpoint.inventory.entities;

import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.repository.*;
import com.smashpoint.inventory.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stock_movements", indexes = {
        @Index(name = "idx_movement_variant", columnList = "variant_id"),
        @Index(name = "idx_movement_created", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private com.smashpoint.catalog.entities.ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StockMovementType type;

    private int quantity;
    private int onHandAfter;
    private int reservedAfter;

    @Column(length = 40)
    private String referenceType;

    @Column(length = 80)
    private String referenceId;

    @Column(length = 300)
    private String note;

    @Column(length = 120)
    private String actor;
}
