package com.smashpoint.cart.beans;

import java.util.List;

public record CouponCodeRequest(@jakarta.validation.constraints.NotBlank(message = "Enter a coupon code") String code) {
    }
