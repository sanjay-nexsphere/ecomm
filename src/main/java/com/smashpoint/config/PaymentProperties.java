package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentProperties {
    private String provider = "mock";
    private long reservationMinutes = 15;
    private long mockAutoCaptureSeconds = 0;
}
