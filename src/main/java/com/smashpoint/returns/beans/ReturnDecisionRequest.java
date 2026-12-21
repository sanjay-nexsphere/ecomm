package com.smashpoint.returns.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record ReturnDecisionRequest(
            @Size(max = 1000) String note
    ) {
    }
