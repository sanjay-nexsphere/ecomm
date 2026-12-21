package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JwtProperties {
    private String secret = "";
    private long expiryHours = 168;
}
