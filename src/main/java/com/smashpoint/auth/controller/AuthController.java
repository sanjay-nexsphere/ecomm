package com.smashpoint.auth.controller;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AdminOtpVerifyRequest;
import com.smashpoint.auth.beans.AuthResponse;
import com.smashpoint.auth.beans.LoginRequest;
import com.smashpoint.auth.beans.OtpRequest;
import com.smashpoint.auth.beans.OtpResponse;
import com.smashpoint.auth.beans.OtpVerifyRequest;
import com.smashpoint.auth.beans.RegisterRequest;
import com.smashpoint.auth.beans.UserSummary;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.OtpPurpose;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.AuthService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    @PostMapping("/register")
    @Operation(summary = "Register with email or mobile and password")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Password sign-in. Staff accounts receive a 2FA challenge.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/otp/request")
    @Operation(summary = "Send a login, signup or guest-checkout OTP")
    public ResponseEntity<OtpResponse> requestOtp(@Valid @RequestBody OtpRequest request) {
        return ResponseEntity.ok(authService.requestOtp(request.identifier(),
                request.purpose() == null ? OtpPurpose.LOGIN : request.purpose()));
    }

    @PostMapping("/otp/verify")
    @Operation(summary = "Verify an OTP and receive a session or guest-checkout token")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return ResponseEntity.ok(authService.verifyOtp(request));
    }

    @PostMapping("/admin/verify-2fa")
    @Operation(summary = "Complete staff sign-in with the second factor")
    public ResponseEntity<AuthResponse> verifyAdmin(@Valid @RequestBody AdminOtpVerifyRequest request) {
        return ResponseEntity.ok(authService.verifyAdminOtp(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummary> me() {
        AuthUser user = currentUserService.current();
        return ResponseEntity.ok(authService.me(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        return ResponseEntity.ok(Map.of("message", "Signed out. Discard the token on the client."));
    }
}
