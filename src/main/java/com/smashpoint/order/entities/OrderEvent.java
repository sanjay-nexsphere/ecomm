package com.smashpoint.order.entities;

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
@Table(name = "order_events", indexes = @Index(name = "idx_order_event_order", columnList = "order_id"))
@Getter
@Setter
@NoArgsConstructor
public class OrderEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OrderEventType type;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(length = 120)
    private String actor;

    public static OrderEvent of(Order order, OrderEventType type, String message, String actor) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setType(type);
        event.setMessage(message);
        event.setActor(actor);
        return event;
    }

}
