package com.smashpoint.order.beans;

import com.smashpoint.payment.beans.PaymentInitView;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CheckoutResponse(
            OrderView order, com.smashpoint.payment.beans.PaymentInitView payment,
            boolean paymentRequired, String message
    ) {
    }
