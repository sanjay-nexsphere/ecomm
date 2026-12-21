package com.smashpoint.auth.service.impl;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.IssuedOtp;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.OtpPurpose;
import com.smashpoint.auth.entities.OtpToken;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.OtpTokenRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.OtpService;
import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private final OtpTokenRepository otpTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final SecureRandom random = new SecureRandom();

    

    @Transactional
    public IssuedOtp issue(String identifier, OtpPurpose purpose, String existingChallengeId) {
        Instant now = Instant.now();
        otpTokenRepository.findFirstByIdentifierAndPurposeOrderByCreatedAtDesc(identifier, purpose)
                .ifPresent(last -> {
                    if (last.getCreatedAt() != null
                            && last.getCreatedAt().isAfter(now.minusSeconds(properties.getOtp().getResendSeconds()))) {
                        long wait = properties.getOtp().getResendSeconds()
                                - ChronoUnit.SECONDS.between(last.getCreatedAt(), now);
                        throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_COOLDOWN",
                                "Please wait " + Math.max(wait, 1) + " seconds before requesting another code.");
                    }
                });
        otpTokenRepository.consumeAll(identifier, purpose);
        String code = String.format("%06d", random.nextInt(1_000_000));
        OtpToken token = new OtpToken();
        token.setIdentifier(identifier);
        token.setPurpose(purpose);
        token.setCodeHash(passwordEncoder.encode(code));
        token.setExpiresAt(now.plus(properties.getOtp().getTtlMinutes(), ChronoUnit.MINUTES));
        if (purpose == OtpPurpose.ADMIN_2FA) {
            token.setChallengeId(existingChallengeId != null ? existingChallengeId : UUID.randomUUID().toString());
        }
        otpTokenRepository.save(token);
        return new IssuedOtp(code, token, properties.getOtp().getTtlMinutes() * 60,
                properties.getOtp().getResendSeconds());
    }

    @Transactional
    public OtpToken validate(String identifier, String code, OtpPurpose purpose) {
        OtpToken token = otpTokenRepository.findFirstByIdentifierAndPurposeOrderByCreatedAtDesc(identifier, purpose)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_NOT_FOUND",
                        "No active code was found. Please request a new OTP."));
        validateToken(token, code);
        return token;
    }

    @Transactional
    public OtpToken validateChallenge(String challengeId, String code) {
        OtpToken token = otpTokenRepository.findByChallengeId(challengeId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_NOT_FOUND",
                        "This sign-in challenge has expired. Please sign in again."));
        validateToken(token, code);
        return token;
    }

    private void validateToken(OtpToken token, String code) {
        if (token.isConsumed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_USED",
                    "That code has already been used. Please request a new one.");
        }
        if (token.isExpired()) {
            token.setConsumed(true);
            otpTokenRepository.save(token);
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED",
                    "That code has expired. Please request a new one.");
        }
        if (token.getAttempts() >= 5) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED",
                    "Too many incorrect attempts. Please request a new code.");
        }
        if (!passwordEncoder.matches(code, token.getCodeHash())) {
            token.setAttempts(token.getAttempts() + 1);
            if (token.getAttempts() >= 5) {
                token.setConsumed(true);
            }
            otpTokenRepository.save(token);
            int remaining = Math.max(0, 5 - token.getAttempts());
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_INCORRECT",
                    "That code is not correct. " + remaining + " attempt(s) remaining.",
                    java.util.Map.of("attemptsRemaining", remaining));
        }
        token.setConsumed(true);
        otpTokenRepository.save(token);
    }

    @Transactional
    public void invalidate(String identifier, OtpPurpose purpose) {
        otpTokenRepository.consumeAll(identifier, purpose);
    }
}
