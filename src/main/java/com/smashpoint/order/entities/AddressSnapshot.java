package com.smashpoint.order.entities;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

@Embeddable
@Getter
@Setter
public class AddressSnapshot {

    @Column(length = 120)
    private String fullName;

    @Column(length = 20)
    private String phone;

    @Column(length = 200)
    private String line1;

    @Column(length = 200)
    private String line2;

    @Column(length = 80)
    private String city;

    @Column(length = 80)
    private String state;

    @Column(length = 10)
    private String pincode;

    @Column(length = 60)
    private String country;

    public static AddressSnapshot of(String fullName, String phone, String line1, String line2,
                                     String city, String state, String pincode, String country) {
        AddressSnapshot snapshot = new AddressSnapshot();
        snapshot.setFullName(fullName);
        snapshot.setPhone(phone);
        snapshot.setLine1(line1);
        snapshot.setLine2(line2);
        snapshot.setCity(city);
        snapshot.setState(state);
        snapshot.setPincode(pincode);
        snapshot.setCountry(country == null ? "India" : country);
        return snapshot;
    }

    public String singleLine() {
        return String.join(", ", line1,
                line2 == null || line2.isBlank() ? "" : line2,
                city, state, pincode, country);
    }
}
