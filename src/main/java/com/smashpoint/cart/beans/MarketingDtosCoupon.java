package com.smashpoint.cart.beans;

import java.util.List;

public record MarketingDtosCoupon(String code, String title, long discount,
                                      boolean freeShipping, String message) {
    }
