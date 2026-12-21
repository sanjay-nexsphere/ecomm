package com.smashpoint.wishlist.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.controller.*;
import com.smashpoint.wishlist.repository.*;
import com.smashpoint.wishlist.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "wishlist_items", uniqueConstraints = {
        @UniqueConstraint(name = "uk_wishlist_user_product", columnNames = {"user_id", "product_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class WishlistItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}
