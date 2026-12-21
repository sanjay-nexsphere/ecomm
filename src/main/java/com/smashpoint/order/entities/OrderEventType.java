package com.smashpoint.order.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public enum OrderEventType {
        PLACED, PAYMENT_PENDING, PAYMENT_SUCCESS, PAYMENT_FAILED, PAYMENT_RETRY,
        CONFIRMED, PACKED, SHIPPED, DELIVERED, CANCELLED, NOTE,
        RETURN_REQUESTED, RETURN_APPROVED, RETURN_REJECTED, RETURN_RECEIVED,
        RETURN_COMPLETED, REFUND_INITIATED, REFUND_COMPLETED, RTO, EXCHANGE_ORDER
    }
