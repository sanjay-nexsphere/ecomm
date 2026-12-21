package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record ConsentRequest(boolean marketingConsent, boolean analyticsConsent, String source) {
    }
