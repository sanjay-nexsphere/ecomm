package com.smashpoint.auth.service.impl;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AddressResponse;
import com.smashpoint.auth.beans.ChangePasswordRequest;
import com.smashpoint.auth.beans.ConsentRequest;
import com.smashpoint.auth.beans.ProfileUpdateRequest;
import com.smashpoint.auth.beans.UserSummary;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.ProfileService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.security.CurrentUserService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    public UserSummary getProfile() {
        return UserSummary.from(currentUserService.requireUserEntity());
    }

    @Transactional
    public UserSummary updateProfile(ProfileUpdateRequest request) {
        User user = currentUserService.requireUserEntity();
        String email = request.email() == null || request.email().isBlank()
                ? null : ContactUtils.normalize(request.email());
        String phone = request.phone() == null || request.phone().isBlank()
                ? null : ContactUtils.normalize(request.phone());
        if (email == null && phone == null) {
            throw ApiException.badRequest("Keep at least an email address or mobile number on your account.");
        }
        if (email != null && !email.equalsIgnoreCase(user.getEmail())
                && userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_TAKEN", "That email is already linked to another account.");
        }
        if (phone != null && !phone.equals(user.getPhone()) && userRepository.existsByPhone(phone)) {
            throw ApiException.conflict("PHONE_TAKEN", "That mobile number is already linked to another account.");
        }
        if (user.getEmail() != null && email == null) {
            throw ApiException.badRequest("Email is required for staff accounts and order receipts.");
        }
        if (!email.equalsIgnoreCase(user.getEmail())) {
            user.setEmailVerified(false);
        }
        if (phone == null || !phone.equals(user.getPhone())) {
            user.setPhoneVerified(false);
        }
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(phone);
        userRepository.save(user);
        return UserSummary.from(user);
    }

    @Transactional
    public UserSummary updateConsent(ConsentRequest request) {
        User user = currentUserService.requireUserEntity();
        user.setMarketingConsent(request.marketingConsent());
        user.setAnalyticsConsent(request.analyticsConsent());
        user.setConsentSource(request.source() == null ? "account" : request.source());
        if (request.marketingConsent()) {
            user.setMarketingConsentAt(Instant.now());
        }
        userRepository.save(user);
        return UserSummary.from(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUserService.requireUserEntity();
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Your current password is incorrect.");
        }
        if (request.newPassword().length() < 8 || !request.newPassword().matches(".*[A-Za-z].*")
                || !request.newPassword().matches(".*\\d.*")) {
            throw ApiException.badRequest("New password must be at least 8 characters and include a letter and a number.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void deleteAccount() {
        User user = currentUserService.requireUserEntity();
        if (user.isStaff()) {
            throw ApiException.forbidden("Staff accounts must be removed by a super admin.");
        }
        // Keep an anonymised record so statutory order, invoice and audit records remain valid.
        user.setName("Deleted customer");
        user.setEmail("deleted-" + user.getId() + "@deleted.invalid");
        user.setPhone(null);
        user.setPasswordHash(null);
        user.setEnabled(false);
        user.setDeletedAt(Instant.now());
        user.setMarketingConsent(false);
        user.setAnalyticsConsent(false);
        userRepository.save(user);
        addressRepository.deleteAll(addressRepository.findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.getId()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportData() {
        User user = currentUserService.requireUserEntity();
        List<AddressResponse> addresses = addressRepository
                .findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.getId())
                .stream().map(AddressResponse::from).toList();
        Map<String, Object> export = new LinkedHashMap<>();
        export.put("exportedAt", Instant.now().toString());
        export.put("profile", UserSummary.from(user));
        export.put("addresses", addresses);
        export.put("note", "Contact privacy@smashpoint.in for order, payment, review and complaint records. "
                + "Those are retained as required by tax and consumer-protection law.");
        return export;
    }
}
