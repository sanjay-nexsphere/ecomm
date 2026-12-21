package com.smashpoint.auth.service;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AdminOtpVerifyRequest;
import com.smashpoint.auth.beans.AuthResponse;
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
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.config.AppProperties;
import com.smashpoint.config.JwtService;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.security.AuthUser;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface AuthService {

    public AuthResponse register(RegisterRequest request);

    public AuthResponse login(LoginRequest request);

    public AuthResponse verifyAdminOtp(AdminOtpVerifyRequest request);

    public OtpResponse requestOtp(String rawIdentifier, OtpPurpose purpose);

    public AuthResponse verifyOtp(OtpVerifyRequest request);

    public UserSummary me(AuthUser authUser);
}
