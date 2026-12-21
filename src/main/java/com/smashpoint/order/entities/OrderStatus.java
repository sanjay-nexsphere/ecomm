package com.smashpoint.order.entities;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;

public enum OrderStatus {
    PAYMENT_PENDING,
    FAILED,
    CONFIRMED,
    PACKED,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    RETURN_REQUESTED,
    RETURNED,
    RTO,
    REFUNDED;

    public boolean isTerminal() {
        return this == CANCELLED || this == REFUNDED || this == RTO;
    }

    public boolean isShipped() {
        return this == SHIPPED || this == DELIVERED || this == RETURN_REQUESTED
                || this == RETURNED || this == REFUNDED;
    }

    public boolean isReturnable() {
        return this == DELIVERED || this == RETURN_REQUESTED;
    }
}
