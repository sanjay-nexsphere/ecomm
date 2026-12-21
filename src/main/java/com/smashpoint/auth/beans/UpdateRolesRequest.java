package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.Role;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record UpdateRolesRequest(
            @NotEmpty(message = "Choose at least one role") Set<Role> roles
    ) {
    }
