package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record SettingsUpdateRequest(
            @NotBlank @Size(max = 100) String storeName,
            @NotBlank @Size(max = 180) String legalName,
            @NotBlank @Email @Size(max = 160) String supportEmail,
            @NotBlank @Size(max = 30) String supportPhone,
            @Size(max = 30) String whatsappNumber,
            @NotBlank @Size(max = 200) String addressLine1,
            @Size(max = 200) String addressLine2,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 80) String state,
            @NotBlank @Pattern(regexp = "^[1-9][0-9]{5}$") String pincode,
            @NotBlank @Size(max = 60) String country,
            @Size(max = 20) String gstin,
            @Size(max = 20) String pan,
            @Size(max = 30) String cin,
            @NotBlank @Size(max = 120) String grievanceOfficerName,
            @NotBlank @Email @Size(max = 160) String grievanceOfficerEmail,
            @NotBlank @Size(max = 30) String grievanceOfficerPhone,
            @NotBlank @Size(max = 300) String grievanceOfficerAddress,
            @Size(max = 300) String nchUrl,
            @NotBlank @Size(max = 3) String currency,
            @Min(0) long freeShippingThreshold,
            @Min(0) long standardShippingFee,
            @Min(0) long codFee,
            @Min(0) long codOrderLimit,
            @Min(0) long minOrderValue,
            @Min(0) @Max(365) int defaultReturnWindowDays,
            @Min(0) int lowStockThreshold,
            boolean taxInclusive,
            @NotBlank @Size(max = 20) String invoicePrefix,
            @NotBlank @Size(max = 10) String orderPrefix,
            @Min(2000) @Max(2100) int darkPatternAuditYear,
            @NotBlank String policyEffectiveDate,
            @NotBlank @Email String privacyEmail,
            @Min(13) @Max(21) int minimumAge
    ) {
    }
