package com.smashpoint.marketing.repository;

import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.controller.*;
import com.smashpoint.marketing.entities.*;
import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.service.*;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("select c from Coupon c where c.active = true and c.publicOffer = true and " +
            "(c.startsAt is null or c.startsAt <= :now) and (c.endsAt is null or c.endsAt >= :now) " +
            "order by c.createdAt desc")
    List<Coupon> findPublic(@Param("now") Instant now);

    @Modifying(flushAutomatically = true)
    @Query("update Coupon c set c.usageCount = c.usageCount + 1 where c.id = :id")
    int incrementUsage(@Param("id") Long id);
}
