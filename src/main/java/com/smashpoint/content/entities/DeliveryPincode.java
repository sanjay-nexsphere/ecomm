package com.smashpoint.content.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import com.smashpoint.inventory.entities.Warehouse;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "delivery_pincodes", indexes = @Index(name = "idx_pincode", columnList = "pincode"))
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPincode extends BaseEntity {

    @Column(nullable = false, unique = true, length = 10)
    private String pincode;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 80)
    private String state;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    private boolean codAvailable = true;
    private int etaMinDays = 2;
    private int etaMaxDays = 4;
    private boolean active = true;
}
