package com.smashpoint.returns.entities;

import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.controller.*;
import com.smashpoint.returns.repository.*;
import com.smashpoint.returns.service.*;

public enum ReturnStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    RECEIVED,
    COMPLETED,
    CANCELLED;

    public boolean isOpen() {
        return this == REQUESTED || this == APPROVED || this == RECEIVED;
    }
}
