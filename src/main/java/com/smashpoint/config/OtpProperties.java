package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OtpProperties {
    private boolean exposeCode = true;
    private long ttlMinutes = 10;
    private long resendSeconds = 60;
}
