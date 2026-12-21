package com.smashpoint.auth.repository;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.OtpPurpose;
import com.smashpoint.auth.entities.OtpToken;
import com.smashpoint.auth.service.*;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    Optional<OtpToken> findFirstByIdentifierAndPurposeOrderByCreatedAtDesc(String identifier, OtpPurpose purpose);

    Optional<OtpToken> findByChallengeId(String challengeId);

    @Modifying
    @Query("update OtpToken o set o.consumed = true where o.identifier = :identifier and o.purpose = :purpose and o.consumed = false")
    int consumeAll(@Param("identifier") String identifier, @Param("purpose") OtpPurpose purpose);

    long deleteByExpiresAtBefore(Instant cutoff);
}
