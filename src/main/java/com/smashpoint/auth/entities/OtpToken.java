package com.smashpoint.auth.entities;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "otp_tokens", indexes = {
        @Index(name = "idx_otp_identifier", columnList = "identifier,purpose"),
        @Index(name = "idx_otp_challenge", columnList = "challengeId")
})
@Getter
@Setter
@NoArgsConstructor
public class OtpToken extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String identifier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OtpPurpose purpose;

    @Column(nullable = false, length = 100)
    private String codeHash;

    @Column(unique = true, length = 60)
    private String challengeId;

    @Column(nullable = false)
    private Instant expiresAt;

    private int attempts;
    private boolean consumed;

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }
}
