package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AcknowledgementDownload(String filename, byte[] bytes) {
    }
