package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminNoteRequest(@NotBlank @Size(max = 2000) String note) {
    }
