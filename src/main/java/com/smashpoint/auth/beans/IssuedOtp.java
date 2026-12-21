package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.OtpToken;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public record IssuedOtp(String code, OtpToken token, long expiresInSeconds, long resendAfterSeconds) {
        }
