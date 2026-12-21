package com.smashpoint.payment.entities;

import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;

public enum PaymentAttemptStatus {
    CREATED,
    PENDING,
    CAPTURED,
    FAILED,
    EXPIRED,
    CANCELLED
}
