package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PublicSettings(
            String storeName, String legalName, String supportEmail, String supportPhone,
            String addressLine1, String addressLine2, String city, String state, String pincode,
            String country, String gstin, String grievanceOfficerName, String grievanceOfficerEmail,
            String grievanceOfficerPhone, String grievanceOfficerAddress, String nchUrl,
            String currency, long freeShippingThreshold, long standardShippingFee, long codFee,
            long codOrderLimit, int defaultReturnWindowDays, int darkPatternAuditYear,
            String policyEffectiveDate, String privacyEmail
    ) {
    }
