package com.smashpoint.catalog.repository;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.PriceHistory;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.service.*;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    @Query("select min(h.newPrice) from PriceHistory h where h.variant.id = :variantId and h.createdAt >= :since")
    Long lowestSince(@Param("variantId") Long variantId, @Param("since") Instant since);

    List<PriceHistory> findTop30ByVariantIdOrderByCreatedAtDesc(Long variantId);
}
