package com.smashpoint.cart.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.cart.beans.*;
import com.smashpoint.cart.controller.*;
import com.smashpoint.cart.repository.*;
import com.smashpoint.cart.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "carts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cart_user", columnNames = "user_id"),
        @UniqueConstraint(name = "uk_cart_guest", columnNames = "guestToken")
})
@Getter
@Setter
@NoArgsConstructor
public class Cart extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 80)
    private String guestToken;

    @Column(length = 40)
    private String couponCode;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<CartItem> items = new ArrayList<>();

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
