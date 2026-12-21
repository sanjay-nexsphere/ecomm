package com.smashpoint.order.entities;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;

public enum OrderItemStatus {
    ACTIVE,
    PARTIALLY_CANCELLED,
    CANCELLED,
    RETURN_REQUESTED,
    PARTIALLY_RETURNED,
    RETURNED,
    EXCHANGED
}
