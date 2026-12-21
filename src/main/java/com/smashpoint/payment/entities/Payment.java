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
@Table(name = "payments", indexes = {
        @Index(name = "idx_payment_order", columnList = "order_id"),
        @Index(name = "idx_payment_provider_order", columnList = "providerOrderId"),
        @Index(name = "idx_payment_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_payment_provider_order", columnNames = "providerOrderId"),
        @UniqueConstraint(name = "uk_payment_attempt_key", columnNames = "idempotencyKey")
})
@Getter
@Setter
@NoArgsConstructor
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProviderType provider;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentAttemptStatus status = PaymentAttemptStatus.CREATED;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(length = 120)
    private String providerOrderId;

    @Column(length = 120)
    private String providerPaymentId;

    @Column(length = 1500)
    private String checkoutUrl;

    @Column(length = 500)
    private String failureReason;

    @Column(length = 500)
    private String signature;

    @Column(length = 120)
    private String idempotencyKey;

    private int attemptNumber = 1;

    private Instant paidAt;
    private Instant expiresAt;

    @Column(length = 100)
    private String providerEventId;

    @Column(length = 1000)
    private String notes;

    public boolean isCaptured() {
        return status == PaymentAttemptStatus.CAPTURED;
    }
}
