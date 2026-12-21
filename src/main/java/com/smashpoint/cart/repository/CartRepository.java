package com.smashpoint.cart.repository;

import com.smashpoint.cart.beans.*;
import com.smashpoint.cart.controller.*;
import com.smashpoint.cart.entities.*;
import com.smashpoint.cart.entities.Cart;
import com.smashpoint.cart.service.*;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUserId(Long userId);

    Optional<Cart> findByGuestToken(String guestToken);

    @Query("select c from Cart c where c.user is not null and c.updatedAt < :cutoff " +
            "and size(c.items) > 0 order by c.updatedAt desc")
    List<Cart> findAbandoned(@Param("cutoff") Instant cutoff);

    @Query("select count(c) from Cart c where c.createdAt >= :from and size(c.items) > 0")
    long countActiveByCreatedSince(@Param("from") Instant from);
}
