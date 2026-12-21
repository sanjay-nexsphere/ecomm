package com.smashpoint.order.entities;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public enum ShipmentStatus {
        CREATED, PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED, RTO, CANCELLED
    }
