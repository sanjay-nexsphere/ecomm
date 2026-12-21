package com.smashpoint.order.beans;

import com.smashpoint.order.entities.AddressSnapshot;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AddressView(String fullName, String phone, String line1, String line2,
                              String city, String state, String pincode, String country) {
        public static AddressView from(AddressSnapshot address) {
            if (address == null) {
                return null;
            }
            return new AddressView(address.getFullName(), address.getPhone(), address.getLine1(),
                    address.getLine2(), address.getCity(), address.getState(), address.getPincode(),
                    address.getCountry());
        }
    }
