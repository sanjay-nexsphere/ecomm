package com.smashpoint.auth.service.impl;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AdminOtpVerifyRequest;
import com.smashpoint.auth.beans.AuthResponse;
import com.smashpoint.auth.beans.IssuedOtp;
import com.smashpoint.auth.beans.LoginRequest;
import com.smashpoint.auth.beans.OtpResponse;
import com.smashpoint.auth.beans.OtpVerifyRequest;
import com.smashpoint.auth.beans.RegisterRequest;
import com.smashpoint.auth.beans.UserSummary;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.OtpPurpose;
import com.smashpoint.auth.entities.OtpToken;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.AuthService;
import com.smashpoint.auth.service.OtpService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.config.AppProperties;
import com.smashpoint.config.JwtService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.security.AuthUser;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final AppProperties properties;

    private static final Set<OtpPurpose> PUBLIC_OTP_PURPOSES =
            EnumSet.of(OtpPurpose.LOGIN, OtpPurpose.SIGNUP, OtpPurpose.GUEST_CHECKOUT);

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email() == null || request.email().isBlank()
                ? null : ContactUtils.normalize(request.email());
        String phone = request.phone() == null || request.phone().isBlank()
                ? null : ContactUtils.normalize(request.phone());
        if (email == null && phone == null) {
            throw ApiException.badRequest("Enter an email address or mobile number.");
        }
        validatePassword(request.password());
        if (email != null && userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_TAKEN", "An account already exists with that email. Try signing in.");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw ApiException.conflict("PHONE_TAKEN", "An account already exists with that mobile number. Try signing in.");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.getRoles().add(Role.CUSTOMER);
        user.setTwoFactorEnabled(false);
        user.setEmailVerified(false);
        user.setPhoneVerified(false);
        if (request.marketingConsent()) {
            user.setMarketingConsent(true);
            user.setMarketingConsentAt(Instant.now());
            user.setConsentSource(request.consentSource() == null ? "signup" : request.consentSource());
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        notificationService.sendEmail(NotificationTypes.WELCOME, email,
                NotificationVariables.of("customerName", user.getName()),
                "USER", String.valueOf(user.getId()));
        if (phone != null) {
            notificationService.sms(phone, "Welcome to SmashPoint! Your account is ready. Shop badminton gear now.",
                    "USER", String.valueOf(user.getId()));
        }
        return tokenResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String identifier = ContactUtils.normalize(request.identifier());
        User user = userRepository.findActiveByIdentifier(identifier)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Email/mobile or password is incorrect."));
        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED",
                    "This account is disabled. Please contact customer care.");
        }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Email/mobile or password is incorrect.");
        }
        if (user.isStaff() && user.isTwoFactorEnabled()) {
            IssuedOtp issued = otpService.issue(identifier, OtpPurpose.ADMIN_2FA, null);
            sendAdminCode(identifier, issued.code());
            return new AuthResponse(null, null, null, null, false, true,
                    issued.token().getChallengeId(), ContactUtils.mask(identifier),
                    properties.getOtp().isExposeCode() ? issued.code() : null,
                    "Enter the verification code sent to " + ContactUtils.mask(identifier) + ".");
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        return tokenResponse(user);
    }

    @Transactional
    public AuthResponse verifyAdminOtp(AdminOtpVerifyRequest request) {
        OtpToken token = otpService.validateChallenge(request.challengeId(), request.code());
        if (token.getPurpose() != OtpPurpose.ADMIN_2FA) {
            throw ApiException.badRequest("That verification code is not valid for sign-in.");
        }
        User user = userRepository.findActiveByIdentifier(token.getIdentifier())
                .filter(User::isEnabled)
                .filter(User::isStaff)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED",
                        "This staff account is not available."));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        return tokenResponse(user);
    }

    @Transactional
    public OtpResponse requestOtp(String rawIdentifier, OtpPurpose purpose) {
        if (purpose == null) {
            purpose = OtpPurpose.LOGIN;
        }
        if (!PUBLIC_OTP_PURPOSES.contains(purpose)) {
            throw ApiException.badRequest("That OTP purpose is not supported here.");
        }
        String identifier = ContactUtils.normalize(rawIdentifier);
        boolean exists = userRepository.findActiveByIdentifier(identifier).isPresent();
        IssuedOtp issued = otpService.issue(identifier, purpose, null);
        int expiryMinutes = (int) Math.max(1L, issued.expiresInSeconds() / 60);
        String otpRefId = issued.token().getId() == null ? null : String.valueOf(issued.token().getId());
        String purposeLabel = purpose == OtpPurpose.GUEST_CHECKOUT
                ? "Use this code to verify your contact details for guest checkout."
                : "Use this code to sign in or create your account.";
        if (ContactUtils.isEmail(identifier)) {
            notificationService.sendEmail(NotificationTypes.OTP, identifier,
                    NotificationVariables.of("code", issued.code(),
                            "expiryMinutes", expiryMinutes,
                            "purposeLine", purposeLabel),
                    "OTP", otpRefId);
        } else {
            notificationService.sms(identifier, "Your SmashPoint OTP is " + issued.code()
                    + ". Expires in " + expiryMinutes + " min. Do not share it.",
                    "OTP", otpRefId);
        }
        return new OtpResponse(purposeLabel, ContactUtils.mask(identifier), !exists,
                properties.getOtp().isExposeCode() ? issued.code() : null,
                issued.expiresInSeconds(), issued.resendAfterSeconds());
    }

    @Transactional
    public AuthResponse verifyOtp(OtpVerifyRequest request) {
        OtpPurpose purpose = request.purpose() == null ? OtpPurpose.LOGIN : request.purpose();
        if (!PUBLIC_OTP_PURPOSES.contains(purpose)) {
            throw ApiException.badRequest("That OTP purpose is not supported here.");
        }
        String identifier = ContactUtils.normalize(request.identifier());
        otpService.validate(identifier, request.code(), purpose);

        if (purpose == OtpPurpose.GUEST_CHECKOUT) {
            String name = request.name() == null || request.name().isBlank() ? "Guest" : request.name().trim();
            String token = jwtService.issueGuestToken(identifier, name);
            return new AuthResponse(token, "Bearer", 45 * 60L, null, true, false,
                    null, ContactUtils.mask(identifier), null,
                    "Contact verified. You can finish guest checkout.");
        }

        User user = userRepository.findActiveByIdentifier(identifier).orElse(null);
        boolean created = false;
        if (user == null) {
            user = new User();
            user.setName(request.name() == null || request.name().isBlank()
                    ? (ContactUtils.isEmail(identifier) ? identifier.substring(0, identifier.indexOf('@')) : "Player")
                    : request.name().trim());
            if (ContactUtils.isEmail(identifier)) {
                user.setEmail(identifier);
                user.setEmailVerified(true);
            } else {
                user.setPhone(identifier);
                user.setPhoneVerified(true);
            }
            user.getRoles().add(Role.CUSTOMER);
            user.setTwoFactorEnabled(false);
            created = true;
        }
        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED",
                    "This account is disabled. Please contact customer care.");
        }
        if (ContactUtils.isEmail(identifier)) {
            user.setEmailVerified(true);
        } else {
            user.setPhoneVerified(true);
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        return tokenResponse(user);
    }

    public UserSummary me(AuthUser authUser) {
        User user = userRepository.findActiveById(authUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_UNAVAILABLE",
                        "Your account is no longer available."));
        return UserSummary.from(user);
    }

    private AuthResponse tokenResponse(User user) {
        return new AuthResponse(jwtService.issueUserToken(user), "Bearer",
                jwtService.getUserExpirySeconds(), UserSummary.from(user), false, false,
                null, null, null, null);
    }

    private void sendAdminCode(String identifier, String code) {
        if (ContactUtils.isEmail(identifier)) {
            notificationService.sendEmail(NotificationTypes.ADMIN_2FA, identifier,
                    NotificationVariables.of("code", code,
                            "expiryMinutes", properties.getOtp().getTtlMinutes()),
                    "ADMIN_2FA", null);
        } else {
            notificationService.sms(identifier, "SmashPoint staff code: " + code + ". Expires in "
                    + properties.getOtp().getTtlMinutes() + " min.", "ADMIN_2FA", null);
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8 || !password.matches(".*[A-Za-z].*")
                || !password.matches(".*\\d.*")) {
            throw ApiException.badRequest("Password must be at least 8 characters and include a letter and a number.");
        }
    }
}
