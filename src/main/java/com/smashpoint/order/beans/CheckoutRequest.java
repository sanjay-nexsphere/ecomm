package com.smashpoint.order.beans;

import com.smashpoint.payment.entities.PaymentMethod;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CheckoutRequest(
            Long addressId,
            AddressInput shippingAddress,
            Boolean billingSameAsShipping,
            AddressInput billingAddress,
            @Email(message = "Enter a valid email") @Size(max = 160) String contactEmail,
            @Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number") String contactPhone,
            @NotNull(message = "Choose a payment method") PaymentMethod paymentMethod,
            @Size(max = 40) String couponCode,
            @Size(max = 1000) String customerNote,
            @NotBlank(message = "Missing idempotency key") @Size(max = 80) String idempotencyKey,
            @AssertTrue(message = "Please accept the terms, returns policy and privacy notice") boolean acceptTerms,
            Boolean saveAddress
    ) {
    }
