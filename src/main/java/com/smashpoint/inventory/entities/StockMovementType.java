package com.smashpoint.inventory.entities;

import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.repository.*;
import com.smashpoint.inventory.service.*;

public enum StockMovementType {
    RECEIPT,
    ADJUSTMENT,
    DAMAGE,
    TRANSFER_IN,
    TRANSFER_OUT,
    RESERVATION,
    RELEASE,
    SALE,
    RETURN,
    CANCELLATION
}
