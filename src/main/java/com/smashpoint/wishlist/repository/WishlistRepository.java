package com.smashpoint.wishlist.repository;

import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.controller.*;
import com.smashpoint.wishlist.entities.*;
import com.smashpoint.wishlist.entities.WishlistItem;
import com.smashpoint.wishlist.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    List<WishlistItem> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<WishlistItem> findByUserIdAndProductId(Long userId, Long productId);

    boolean existsByUserIdAndProductId(Long userId, Long productId);

    long deleteByUserIdAndProductId(Long userId, Long productId);
}
