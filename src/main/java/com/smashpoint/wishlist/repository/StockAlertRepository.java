package com.smashpoint.wishlist.repository;

import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.controller.*;
import com.smashpoint.wishlist.entities.*;
import com.smashpoint.wishlist.entities.StockAlert;
import com.smashpoint.wishlist.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    List<StockAlert> findByVariantIdAndNotifiedFalse(Long variantId);

    Optional<StockAlert> findByUserIdAndVariantIdAndNotifiedFalse(Long userId, Long variantId);

    List<StockAlert> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndVariantIdAndNotifiedFalse(Long userId, Long variantId);
}
