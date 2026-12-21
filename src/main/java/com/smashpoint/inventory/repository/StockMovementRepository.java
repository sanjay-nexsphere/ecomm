package com.smashpoint.inventory.repository;

import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.entities.*;
import com.smashpoint.inventory.entities.StockMovement;
import com.smashpoint.inventory.service.*;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("select m from StockMovement m join fetch m.variant v join fetch m.warehouse w " +
            "where (:variantId is null or v.id = :variantId) order by m.createdAt desc")
    Page<StockMovement> search(@Param("variantId") Long variantId, Pageable pageable);

    List<StockMovement> findTop50ByVariantIdOrderByCreatedAtDesc(Long variantId);
}
