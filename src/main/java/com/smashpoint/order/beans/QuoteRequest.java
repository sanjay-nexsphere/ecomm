package com.smashpoint.order.beans;

import com.smashpoint.payment.entities.PaymentMethod;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record QuoteRequest(
            Long addressId,
            AddressInput shippingAddress,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 40) String couponCode
    ) {
    }
