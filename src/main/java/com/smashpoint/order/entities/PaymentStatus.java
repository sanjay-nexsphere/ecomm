package com.smashpoint.order.entities;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;

public enum PaymentStatus {
    PENDING,
    PAID,
    COD_PENDING,
    FAILED,
    CANCELLED,
    PARTIALLY_REFUNDED,
    REFUNDED
}
