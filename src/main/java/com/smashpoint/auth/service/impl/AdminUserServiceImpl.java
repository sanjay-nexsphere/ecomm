package com.smashpoint.auth.service.impl;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AddressResponse;
import com.smashpoint.auth.beans.RoleOption;
import com.smashpoint.auth.beans.StatusResponse;
import com.smashpoint.auth.beans.ToggleRequest;
import com.smashpoint.auth.beans.UpdateRolesRequest;
import com.smashpoint.auth.beans.UserDetail;
import com.smashpoint.auth.beans.UserRow;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.AdminUserService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.security.AuthUser;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserServiceImpl implements AdminUserService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public PagedResponse<UserRow> search(String q, Role role, Boolean enabled,
                                                       int page, int size) {
        return PagedResponse.of(userRepository.adminSearch(blankToNull(q), role, enabled,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))), this::row);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserRow> customers(String q, int page, int size) {
        return search(q, Role.CUSTOMER, true, page, size);
    }

    @Transactional(readOnly = true)
    public UserDetail detail(Long id) {
        User user = requireUser(id);
        List<AddressResponse> addresses = addressRepository
                .findByUserIdOrderByDefaultShippingDescCreatedAtDesc(id).stream()
                .map(AddressResponse::from).toList();
        return new UserDetail(row(user), addresses);
    }

    @Transactional
    public UserRow updateRoles(Long id, UpdateRolesRequest request,
                                             AuthUser actor) {
        User user = requireUser(id);
        Set<Role> roles = request.roles();
        if (roles == null || roles.isEmpty()) {
            throw ApiException.badRequest("Choose at least one role.");
        }
        if (user.hasRole(Role.SUPER_ADMIN) && !roles.contains(Role.SUPER_ADMIN)
                && userRepository.countByRolesContaining(Role.SUPER_ADMIN) <= 1) {
            throw ApiException.conflict("LAST_SUPER_ADMIN",
                    "You cannot remove the last super admin. Assign another super admin first.");
        }
        user.setRoles(roles.stream().collect(Collectors.toCollection(java.util.HashSet::new)));
        user.setTwoFactorEnabled(roles.stream().anyMatch(Role::isStaff));
        userRepository.save(user);
        return row(user);
    }

    @Transactional
    public UserRow setEnabled(Long id, ToggleRequest request, AuthUser actor) {
        User user = requireUser(id);
        if (actor != null && actor.id() != null && actor.id().equals(id) && !request.enabled()) {
            throw ApiException.conflict("CANNOT_DISABLE_SELF", "You cannot disable your own account.");
        }
        if (!request.enabled() && user.hasRole(Role.SUPER_ADMIN)
                && userRepository.countByRolesContaining(Role.SUPER_ADMIN) <= 1
                && user.isEnabled()) {
            throw ApiException.conflict("LAST_SUPER_ADMIN",
                    "You cannot disable the last active super admin.");
        }
        user.setEnabled(request.enabled());
        userRepository.save(user);
        if (!request.enabled()) {
            try {
                String reason = request.reason() == null || request.reason().isBlank()
                        ? "No reason was provided. Contact support for details."
                        : request.reason().trim();
                notificationService.sendEmail(NotificationTypes.ACCOUNT_DISABLED, user.getEmail(),
                        NotificationVariables.of("customerName", user.getName(), "reason", reason),
                        "USER", String.valueOf(user.getId()));
            } catch (Exception ex) {
                log.warn("Could not send account status email: {}", ex.getMessage());
            }
        }
        return row(user);
    }

    @Transactional
    public StatusResponse resetPassword(Long id, AuthUser actor) {
        User user = requireUser(id);
        String temporary = temporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporary));
        userRepository.save(user);
        String message = "A temporary password has been generated and sent to the account holder.";
        try {
            if (user.getEmail() != null) {
                notificationService.sendEmail(NotificationTypes.TEMPORARY_PASSWORD, user.getEmail(),
                        NotificationVariables.of("customerName", user.getName(),
                                "temporaryPassword", temporary),
                        "USER", String.valueOf(user.getId()));
            } else if (user.getPhone() != null) {
                notificationService.sms(user.getPhone(),
                        "SmashPoint temporary password: " + temporary + ". Change it after signing in.",
                        "USER", String.valueOf(user.getId()));
            } else {
                throw ApiException.badRequest("This account has no email or mobile number on file.");
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Could not deliver temporary password: {}", ex.getMessage());
            message = "The password was reset, but the message could not be delivered. "
                    + "Share the new credentials through a secure channel.";
        }
        return new StatusResponse(message);
    }

    public List<RoleOption> roles() {
        return Arrays.stream(Role.values())
                .map(role -> new RoleOption(role.name(), role.getLabel())).toList();
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found."));
    }

    private UserRow row(User user) {
        return new UserRow(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getRoles().stream().map(Enum::name).sorted().toList(), user.isEnabled(),
                user.isEmailVerified(), user.isPhoneVerified(), user.isTwoFactorEnabled(),
                user.isMarketingConsent(), user.getCreatedAt(), user.getLastLoginAt(),
                orderRepository.countByUserId(user.getId()),
                orderRepository.totalSpentByUser(user.getId()));
    }

    private String temporaryPassword() {
        StringBuilder builder = new StringBuilder("Sp");
        for (int i = 0; i < 8; i++) {
            builder.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        builder.append(RANDOM.nextInt(10));
        return builder.toString();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
