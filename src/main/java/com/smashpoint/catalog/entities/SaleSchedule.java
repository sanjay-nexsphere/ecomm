package com.smashpoint.catalog.entities;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sale_schedules", indexes = @Index(name = "idx_sale_schedule", columnList = "status,startsAt,endsAt"))
@Getter
@Setter
@NoArgsConstructor
public class SaleSchedule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    private long salePrice;
    private Instant startsAt;
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.SCHEDULED;

    @Column(length = 120)
    private String createdBy;

}
