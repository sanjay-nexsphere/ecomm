package com.smashpoint.auth.entities;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email"),
        @Index(name = "idx_user_phone", columnList = "phone")
})
@Getter
@Setter
@NoArgsConstructor
public class User extends BaseEntity {

    @Column(unique = true, length = 160)
    private String email;

    @Column(unique = true, length = 20)
    private String phone;

    @Column(length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 120)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 40)
    private Set<Role> roles = new HashSet<>();

    private boolean enabled = true;
    private boolean emailVerified;
    private boolean phoneVerified;
    private boolean twoFactorEnabled = true;

    private boolean marketingConsent;
    private Instant marketingConsentAt;
    private boolean analyticsConsent;
    private String consentSource;

    private Instant lastLoginAt;
    private Instant deletedAt;

    public boolean isStaff() {
        return roles.stream().anyMatch(Role::isStaff);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }
}
