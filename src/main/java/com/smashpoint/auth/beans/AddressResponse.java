package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.Address;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record AddressResponse(
            Long id, String label, String fullName, String phone, String line1, String line2,
            String city, String state, String pincode, String country,
            boolean defaultShipping, boolean defaultBilling
    ) {
        public static AddressResponse from(Address address) {
            return new AddressResponse(address.getId(), address.getLabel(), address.getFullName(),
                    address.getPhone(), address.getLine1(), address.getLine2(), address.getCity(),
                    address.getState(), address.getPincode(), address.getCountry(),
                    address.isDefaultShipping(), address.isDefaultBilling());
        }
    }
