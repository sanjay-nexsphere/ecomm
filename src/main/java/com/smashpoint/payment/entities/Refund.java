package com.smashpoint.payment.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.entities.Order;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "refunds", indexes = {
        @Index(name = "idx_refund_order", columnList = "order_id"),
        @Index(name = "idx_refund_payment", columnList = "payment_id")
}, uniqueConstraints = @UniqueConstraint(name = "uk_refund_key", columnNames = "idempotencyKey"))
@Getter
@Setter
@NoArgsConstructor
public class Refund extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Column(nullable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundStatus status = RefundStatus.PENDING;

    @Column(length = 120)
    private String providerRefundId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(length = 120)
    private String requestedBy;

    @Column(length = 120)
    private String idempotencyKey;

    @Column(length = 500)
    private String failureReason;

    private Instant processedAt;

    /** True once this refund has been deducted from the order's refunded amount. */
    private boolean accounted;
}
