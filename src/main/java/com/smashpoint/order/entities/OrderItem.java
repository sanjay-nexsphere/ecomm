package com.smashpoint.order.entities;

import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "order_items", indexes = {
        @Index(name = "idx_order_item_order", columnList = "order_id"),
        @Index(name = "idx_order_item_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(nullable = false, length = 200)
    private String productName;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(length = 120)
    private String brand;

    @Column(length = 500)
    private String optionSummary;

    @Column(length = 1000)
    private String imageUrl;

    @Column(length = 20)
    private String hsnCode;

    private int quantity;
    private long unitPrice;
    private long mrp;
    private long discountShare;
    private long lineTotal;
    private long taxableValue;
    private long taxAmount;
    private int taxRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderItemStatus status = OrderItemStatus.ACTIVE;

    private int cancelledQuantity;
    private int returnedQuantity;
    private long refundedAmount;

    private Long warehouseId;
    private Long inventoryId;

    @Column(nullable = false, length = 40)
    private String sellerId = "SELF";

    public int activeQuantity() {
        return Math.max(quantity - cancelledQuantity - returnedQuantity, 0);
    }
}
