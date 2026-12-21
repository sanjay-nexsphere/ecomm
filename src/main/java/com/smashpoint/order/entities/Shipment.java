package com.smashpoint.order.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shipments", indexes = {
        @Index(name = "idx_shipment_order", columnList = "order_id"),
        @Index(name = "idx_shipment_awb", columnList = "awb")
}, uniqueConstraints = @UniqueConstraint(name = "uk_shipment_order", columnNames = "order_id"))
@Getter
@Setter
@NoArgsConstructor
public class Shipment extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(length = 120)
    private String courierName;

    @Column(length = 80)
    private String awb;

    @Column(length = 500)
    private String trackingUrl;

    @Column(length = 500)
    private String labelUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentStatus status = ShipmentStatus.CREATED;

    private Instant pickupScheduledAt;
    private Instant shippedAt;
    private Instant deliveredAt;
    private Instant etaAt;

    @Column(length = 300)
    private String note;

}
