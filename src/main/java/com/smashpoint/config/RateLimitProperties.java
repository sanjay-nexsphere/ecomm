package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RateLimitProperties {
    private boolean enabled = true;
    private int generalPerMinute = 300;
    private int sensitivePerMinute = 30;
}
