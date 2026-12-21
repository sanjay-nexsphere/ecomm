package com.smashpoint.cart.service;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.cart.beans.*;
import com.smashpoint.cart.beans.CartItemView;
import com.smashpoint.cart.beans.CartView;
import com.smashpoint.cart.beans.MarketingDtosCoupon;
import com.smashpoint.cart.controller.*;
import com.smashpoint.cart.entities.*;
import com.smashpoint.cart.entities.Cart;
import com.smashpoint.cart.entities.CartItem;
import com.smashpoint.cart.repository.*;
import com.smashpoint.cart.repository.CartRepository;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.marketing.beans.CouponApplication;
import com.smashpoint.marketing.beans.CouponLine;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.security.AuthUser;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface CartService {

    public Cart resolve(AuthUser auth, String guestToken, boolean create);

    public CartView view(Cart cart);

    public CartView viewCurrent(AuthUser auth, String guestToken);

    public CartView addItem(AuthUser auth, String guestToken, Long variantId, int quantity);

    public CartView updateItem(AuthUser auth, String guestToken, Long itemId, int quantity);

    public CartView removeItem(AuthUser auth, String guestToken, Long itemId);

    public CartView applyCoupon(AuthUser auth, String guestToken, String code);

    public CartView removeCoupon(AuthUser auth, String guestToken);

    public CartView merge(AuthUser auth, String guestToken);

    public void clear(Cart cart);

    public Cart getForCheckout(AuthUser auth, String guestToken);

    public CartView buildView(Cart cart, String message);

    public long subtotal(Cart cart);

    public List<CouponLine> couponLines(Cart cart);

    public static long includedTax(long amount, int rate) {
            if (rate <= 0) {
                return 0;
            }
            return Math.round(amount * (rate / (100.0 + rate)));
        }
}
