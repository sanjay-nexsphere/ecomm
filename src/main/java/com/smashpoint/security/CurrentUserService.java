package com.smashpoint.security;

import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public AuthUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthUser authUser)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue.");
        }
        return authUser;
    }

    public AuthUser currentOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthUser authUser)) {
            return null;
        }
        return authUser;
    }

    public Long userIdOrNull() {
        AuthUser user = currentOrNull();
        return user == null ? null : user.id();
    }

    public AuthUser requireCustomer() {
        AuthUser user = current();
        if (user.guest() || user.id() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_REQUIRED",
                    "Please create an account or sign in to continue.");
        }
        return user;
    }

    public User requireUserEntity() {
        AuthUser authUser = requireCustomer();
        return userRepository.findActiveById(authUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED",
                        "Your account is no longer available."));
    }

    public User userEntityOrNull() {
        Long id = userIdOrNull();
        return id == null ? null : userRepository.findActiveById(id).orElse(null);
    }

    public void requireStaff() {
        AuthUser user = current();
        if (user.guest() || !user.isStaff()) {
            throw ApiException.forbidden("Staff access is required.");
        }
    }

    public void requireAnyRole(Role... roles) {
        AuthUser user = current();
        for (Role role : roles) {
            if (user.hasRole(role)) {
                return;
            }
        }
        throw ApiException.forbidden("You do not have permission to do that.");
    }
}
