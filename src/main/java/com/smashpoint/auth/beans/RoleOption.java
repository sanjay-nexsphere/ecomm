package com.smashpoint.auth.beans;

import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record RoleOption(String value, String label) {
    }
