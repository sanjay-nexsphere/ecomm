package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StoreSettingsProperties {
    private String storeName = "SmashPoint";
    private String legalName = "SmashPoint Sports Private Limited";
    private String supportEmail = "support@nexsphereinn.com";
    private String supportPhone = "+91-9971632893";
    private String whatsappNumber = "+91-9971632893";

    private String addressLine1 = "42, Court Road, Indiranagar";
    private String addressLine2 = "Near Stadium Metro";
    private String city = "Bengaluru";
    private String state = "Karnataka";
    private String pincode = "560038";
    private String country = "India";
    private String gstin = "29ABCDE1234F1Z5";
    private String pan = "ABCDE1234F";
    private String cin = "U36900KA2024PTC000000";

    private String grievanceOfficerName = "Mr. Sanjay Ambatkar";
    private String grievanceOfficerEmail = "sanjay.ambatkar@nexsphereinn.com";
    private String grievanceOfficerPhone = "+91-9971632893";
    private String grievanceOfficerAddress = "Kharadi, Pune";
    private String nchUrl = "https://consumerhelpline.gov.in/";

    private String currency = "INR";
    private long freeShippingThreshold = 149_900;
    private long standardShippingFee = 7_900;
    private long codFee = 4_900;
    private long codOrderLimit = 2_000_000;
    private long minOrderValue = 0;
    private int defaultReturnWindowDays = 7;
    private int lowStockThreshold = 5;
    private boolean taxInclusive = true;

    private String invoicePrefix = "SP/INV";
    private String orderPrefix = "SP";
    private int darkPatternAuditYear = 2026;
    private String policyEffectiveDate = "1 January 2027";
    private String privacyEmail = "privacy@smashpoint.in";
    private int minimumAge = 18;
}
