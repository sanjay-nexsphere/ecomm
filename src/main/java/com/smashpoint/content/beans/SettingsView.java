package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record SettingsView(
            Long id, String storeName, String legalName, String supportEmail, String supportPhone,
            String whatsappNumber, String addressLine1, String addressLine2, String city, String state,
            String pincode, String country, String gstin, String pan, String cin,
            String grievanceOfficerName, String grievanceOfficerEmail, String grievanceOfficerPhone,
            String grievanceOfficerAddress, String nchUrl, String currency,
            long freeShippingThreshold, long standardShippingFee, long codFee, long codOrderLimit,
            long minOrderValue, int defaultReturnWindowDays, int lowStockThreshold, boolean taxInclusive,
            String invoicePrefix, String orderPrefix, int darkPatternAuditYear, String policyEffectiveDate,
            String privacyEmail, int minimumAge
    ) {
    }
