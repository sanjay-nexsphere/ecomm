package com.smashpoint.content.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "banners", indexes = @Index(name = "idx_banner_active", columnList = "active,position"))
@Getter
@Setter
@NoArgsConstructor
public class Banner extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 400)
    private String subtitle;

    @Column(length = 60)
    private String ctaLabel;

    @Column(length = 500)
    private String targetUrl;

    @Column(length = 1000)
    private String imageUrl;

    @Column(length = 30)
    private String theme = "lime";

    private int position;
    private boolean active = true;
    private boolean publicOffer;
    private Instant startsAt;
    private Instant endsAt;
}
