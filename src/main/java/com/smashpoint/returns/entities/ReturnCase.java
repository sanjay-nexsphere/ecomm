package com.smashpoint.returns.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.beans.ReturnResolution;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.controller.*;
import com.smashpoint.returns.repository.*;
import com.smashpoint.returns.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "return_cases", indexes = {
        @Index(name = "idx_return_order", columnList = "order_id"),
        @Index(name = "idx_return_user", columnList = "user_id"),
        @Index(name = "idx_return_status", columnList = "status")
}, uniqueConstraints = @UniqueConstraint(name = "uk_return_number", columnNames = "returnNumber"))
@Getter
@Setter
@NoArgsConstructor
public class ReturnCase extends BaseEntity {

    @Column(nullable = false, length = 40)
    private String returnNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReturnResolution resolution;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnStatus status = ReturnStatus.REQUESTED;

    @Column(nullable = false, length = 120)
    private String reason;

    @Column(columnDefinition = "text", length = 2000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "return_images", joinColumns = @JoinColumn(name = "return_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 1000)
    private List<String> images = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replacement_variant_id")
    private ProductVariant replacementVariant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replacement_order_id")
    private Order replacementOrder;

    private long refundAmount;

    @Column(length = 1000)
    private String adminNote;

    @Column(length = 500)
    private String rejectionReason;

    private Instant requestedAt;
    private Instant approvedAt;
    private Instant receivedAt;
    private Instant completedAt;
    private Instant cancelledAt;
}
