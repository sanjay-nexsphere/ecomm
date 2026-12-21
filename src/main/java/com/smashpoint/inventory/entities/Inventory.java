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
@Table(name = "inventory", uniqueConstraints = {
        @UniqueConstraint(name = "uk_inventory_variant_warehouse", columnNames = {"variant_id", "warehouse_id"})
}, indexes = {
        @Index(name = "idx_inventory_variant", columnList = "variant_id"),
        @Index(name = "idx_inventory_warehouse", columnList = "warehouse_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Inventory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    private int onHand;
    private int reserved;
    private int lowStockThreshold = 5;

    @Version
    private long version;

    public int available() {
        return Math.max(onHand - reserved, 0);
    }
}
