package com.smashpoint.content.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "store_settings")
@Getter
@Setter
@NoArgsConstructor
public class StoreSettings extends BaseEntity {

    private String storeName;
    private String legalName;
    private String supportEmail;
    private String supportPhone;
    private String whatsappNumber;

    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String gstin;
    private String pan;
    private String cin;

    private String grievanceOfficerName;
    private String grievanceOfficerEmail;
    private String grievanceOfficerPhone;
    private String grievanceOfficerAddress;
    private String nchUrl;

    private String currency;
    private long freeShippingThreshold;
    private long standardShippingFee;
    private long codFee;
    private long codOrderLimit;
    private long minOrderValue;
    private int defaultReturnWindowDays;
    private int lowStockThreshold;
    private boolean taxInclusive;

    private String invoicePrefix;
    private String orderPrefix;
    private int darkPatternAuditYear;
    private String policyEffectiveDate;
    private String privacyEmail;
    private int minimumAge;
}
