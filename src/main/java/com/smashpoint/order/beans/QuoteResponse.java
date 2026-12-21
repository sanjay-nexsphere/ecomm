package com.smashpoint.order.beans;

import com.smashpoint.payment.entities.PaymentMethod;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record QuoteResponse(
            List<QuoteItem> items, long subtotal, long discount, long shippingFee, long codFee,
            long taxIncluded, long total, String couponCode, String couponTitle, long couponDiscount,
            boolean freeShippingCoupon, PaymentMethod paymentMethod, boolean codAvailable, String codReason,
            boolean serviceable, String serviceabilityMessage, int etaMinDays, int etaMaxDays,
            String pincode, String city, String state, String currency
    ) {
    }
