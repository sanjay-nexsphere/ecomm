package com.smashpoint.home.beans;

import java.util.List;

public record HomeStats(
            long products, long reviews, long customers, long deliveredOrders,
            String deliveryNote, String returnPromise
    ) {
    }
