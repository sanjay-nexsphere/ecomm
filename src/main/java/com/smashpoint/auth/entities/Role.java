package com.smashpoint.auth.entities;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;
import java.util.Arrays;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Role {
    CUSTOMER("Customer"),
    CATALOGUE_MANAGER("Catalogue manager"),
    INVENTORY_STAFF("Inventory & fulfilment"),
    CUSTOMER_SUPPORT("Customer support"),
    MARKETING_MANAGER("Marketing manager"),
    FINANCE("Finance"),
    GRIEVANCE_OFFICER("Grievance officer"),
    SUPER_ADMIN("Super admin");

    private final String label;

    public boolean isStaff() {
        return this != CUSTOMER;
    }

    public static Set<Role> staffRoles() {
        return Set.of(CATALOGUE_MANAGER, INVENTORY_STAFF, CUSTOMER_SUPPORT,
                MARKETING_MANAGER, FINANCE, GRIEVANCE_OFFICER, SUPER_ADMIN);
    }

    public static Role fromString(String value) {
        return Arrays.stream(values())
                .filter(r -> r.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + value));
    }
}
