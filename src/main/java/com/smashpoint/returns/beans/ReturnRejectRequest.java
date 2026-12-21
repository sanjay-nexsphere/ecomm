package com.smashpoint.returns.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record ReturnRejectRequest(
            @NotBlank(message = "Tell the customer why the return was rejected")
            @Size(max = 500) String reason
    ) {
    }
