package com.smashpoint.security;

import com.smashpoint.auth.entities.Role;
import java.util.Set;

public record AuthUser(
        Long id,
        String name,
        String email,
        String phone,
        Set<Role> roles,
        boolean guest,
        String guestContact
) {
    public boolean isGuest() {
        return guest;
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public boolean isStaff() {
        return roles.stream().anyMatch(Role::isStaff);
    }
}
