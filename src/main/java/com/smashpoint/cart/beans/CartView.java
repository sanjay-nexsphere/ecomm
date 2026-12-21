package com.smashpoint.cart.beans;

import java.util.List;

public record CartView(
            String cartToken, int itemCount, List<CartItemView> items, long subtotal, long discount,
            long shippingEstimate, long taxIncluded, long totalEstimate, boolean freeShipping,
            long freeShippingThreshold, MarketingDtosCoupon coupon, String couponInvalidReason,
            List<String> issues, String message
    ) {
    }
