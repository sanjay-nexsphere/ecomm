package com.smashpoint.cart.service.impl;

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
import com.smashpoint.cart.service.*;
import com.smashpoint.cart.service.CartService;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.common.StorageService;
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

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;
    private final ContentService contentService;
    private final StorageService storageService;

    private static final int MAX_LINE_QUANTITY = 10;

    @Transactional
    public Cart resolve(AuthUser auth, String guestToken, boolean create) {
        if (auth != null && auth.id() != null) {
            return cartRepository.findByUserId(auth.id()).orElseGet(() -> {
                if (!create) {
                    throw ApiException.notFound("Cart is empty.");
                }
                User user = userRepository.findActiveById(auth.id())
                        .orElseThrow(() -> ApiException.notFound("User not found."));
                Cart cart = new Cart();
                cart.setUser(user);
                return cartRepository.save(cart);
            });
        }
        if (guestToken != null && !guestToken.isBlank()) {
            Optional<Cart> existing = cartRepository.findByGuestToken(guestToken);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        if (!create) {
            throw ApiException.notFound("Cart is empty.");
        }
        String token = guestToken != null && guestToken.matches("^[A-Za-z0-9-]{10,80}$")
                ? guestToken : UUID.randomUUID().toString();
        Cart cart = new Cart();
        cart.setGuestToken(token);
        return cartRepository.save(cart);
    }

    @Transactional
    public CartView view(Cart cart) {
        return buildView(cart, null);
    }

    @Transactional
    public CartView viewCurrent(AuthUser auth, String guestToken) {
        return buildView(resolve(auth, guestToken, true), null);
    }

    @Transactional
    public CartView addItem(AuthUser auth, String guestToken, Long variantId, int quantity) {
        Cart cart = resolve(auth, guestToken, true);
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Product variant not found."));
        if (!variant.isActive() || !variant.getProduct().isActive()) {
            throw ApiException.badRequest("That product is no longer available.");
        }
        if (quantity < 1) {
            throw ApiException.badRequest("Choose a quantity of at least 1.");
        }
        Optional<CartItem> existing = cart.getItems().stream()
                .filter(i -> i.getVariant().getId().equals(variantId)).findFirst();
        int target = (existing.map(CartItem::getQuantity).orElse(0)) + quantity;
        if (target > MAX_LINE_QUANTITY) {
            throw ApiException.badRequest("You can add up to " + MAX_LINE_QUANTITY + " units of one variant.");
        }
        int available = Math.max(variant.getAvailableStock(), 0);
        if (target > available) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    available == 0 ? "That variant is out of stock."
                            : "Only " + available + " unit(s) available. Your cart already has "
                            + (target - quantity) + ".",
                    Map.of("available", available, "variantId", variantId));
        }
        if (existing.isPresent()) {
            existing.get().setQuantity(target);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setVariant(variant);
            item.setQuantity(quantity);
            cart.getItems().add(item);
        }
        touch(cart);
        cartRepository.save(cart);
        return buildView(cart, "Added to bag.");
    }

    @Transactional
    public CartView updateItem(AuthUser auth, String guestToken, Long itemId, int quantity) {
        Cart cart = resolve(auth, guestToken, false);
        CartItem item = cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Cart item not found."));
        if (quantity <= 0) {
            cart.getItems().remove(item);
            touch(cart);
            cartRepository.save(cart);
            return buildView(cart, "Item removed.");
        }
        if (quantity > MAX_LINE_QUANTITY) {
            throw ApiException.badRequest("Maximum " + MAX_LINE_QUANTITY + " units per line.");
        }
        int available = Math.max(item.getVariant().getAvailableStock(), 0);
        if (quantity > available) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Only " + available + " unit(s) available.", Map.of("available", available));
        }
        item.setQuantity(quantity);
        touch(cart);
        cartRepository.save(cart);
        return buildView(cart, "Bag updated.");
    }

    @Transactional
    public CartView removeItem(AuthUser auth, String guestToken, Long itemId) {
        Cart cart = resolve(auth, guestToken, false);
        boolean removed = cart.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) {
            throw ApiException.notFound("Cart item not found.");
        }
        touch(cart);
        cartRepository.save(cart);
        return buildView(cart, "Item removed.");
    }

    @Transactional
    public CartView applyCoupon(AuthUser auth, String guestToken, String code) {
        Cart cart = resolve(auth, guestToken, false);
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("Add something to your bag before applying a coupon.");
        }
        List<CouponLine> lines = couponLines(cart);
        long subtotal = subtotal(cart);
        CouponApplication application = couponService.validate(code, auth == null ? null : auth.id(),
                subtotal, lines);
        cart.setCouponCode(application.coupon().getCode());
        touch(cart);
        cartRepository.save(cart);
        return buildView(cart, application.coupon().getCode() + " applied.");
    }

    @Transactional
    public CartView removeCoupon(AuthUser auth, String guestToken) {
        Cart cart = resolve(auth, guestToken, false);
        cart.setCouponCode(null);
        touch(cart);
        cartRepository.save(cart);
        return buildView(cart, "Coupon removed.");
    }

    @Transactional
    public CartView merge(AuthUser auth, String guestToken) {
        if (auth == null || auth.id() == null) {
            throw ApiException.forbidden("Sign in to merge your bag.");
        }
        Cart userCart = resolve(auth, null, true);
        if (guestToken == null || guestToken.isBlank()) {
            return buildView(userCart, "Signed in. Your bag is ready.");
        }
        Optional<Cart> guestOpt = cartRepository.findByGuestToken(guestToken);
        if (guestOpt.isEmpty()) {
            return buildView(userCart, "Signed in. Your bag is ready.");
        }
        Cart guestCart = guestOpt.get();
        if (guestCart.getId().equals(userCart.getId())) {
            return buildView(userCart, null);
        }
        int skipped = 0;
        for (CartItem guestItem : List.copyOf(guestCart.getItems())) {
            int available = Math.max(guestItem.getVariant().getAvailableStock(), 0);
            if (available <= 0) {
                skipped++;
                continue;
            }
            Optional<CartItem> existing = userCart.getItems().stream()
                    .filter(i -> i.getVariant().getId().equals(guestItem.getVariant().getId()))
                    .findFirst();
            if (existing.isPresent()) {
                int merged = Math.min(existing.get().getQuantity() + guestItem.getQuantity(),
                        Math.min(available, MAX_LINE_QUANTITY));
                existing.get().setQuantity(merged);
            } else {
                CartItem copy = new CartItem();
                copy.setCart(userCart);
                copy.setVariant(guestItem.getVariant());
                copy.setQuantity(Math.min(guestItem.getQuantity(), Math.min(available, MAX_LINE_QUANTITY)));
                userCart.getItems().add(copy);
            }
        }
        if (userCart.getCouponCode() == null) {
            userCart.setCouponCode(guestCart.getCouponCode());
        }
        guestCart.getItems().clear();
        guestCart.setCouponCode(null);
        cartRepository.save(guestCart);
        cartRepository.delete(guestCart);
        touch(userCart);
        cartRepository.save(userCart);
        String message = skipped > 0
                ? "Signed in. " + skipped + " out-of-stock item(s) were not merged."
                : "Signed in. Your guest bag was merged.";
        return buildView(userCart, message);
    }

    @Transactional
    public void clear(Cart cart) {
        cart.getItems().clear();
        cart.setCouponCode(null);
        touch(cart);
        cartRepository.save(cart);
    }

    @Transactional(readOnly = true)
    public Cart getForCheckout(AuthUser auth, String guestToken) {
        Cart cart;
        if (auth != null && auth.id() != null) {
            cart = cartRepository.findByUserId(auth.id())
                    .orElseThrow(() -> ApiException.badRequest("Your bag is empty."));
        } else if (auth != null && auth.guest()) {
            if (guestToken == null || guestToken.isBlank()) {
                throw ApiException.badRequest("Your cart session expired. Please add items again.");
            }
            cart = cartRepository.findByGuestToken(guestToken)
                    .orElseThrow(() -> ApiException.badRequest("Your cart session expired. Please add items again."));
        } else {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "VERIFY_CONTACT",
                    "Verify your mobile or email to continue.");
        }
        if (cart.getItems().isEmpty()) {
            throw ApiException.badRequest("Your bag is empty.");
        }
        // Force lazy item/product data to load for the checkout calculation.
        cart.getItems().forEach(i -> {
            i.getVariant().getProduct().getName();
            i.getVariant().getOptionValues().size();
        });
        return cart;
    }

    @Transactional(readOnly = true)
    public CartView buildView(Cart cart, String message) {
        StoreSettings settings = contentService.settings();
        List<CartItem> items = cart.getItems();
        List<CartItemView> itemViews = new ArrayList<>();
        List<String> issues = new ArrayList<>();
        long subtotal = 0;
        long taxIncluded = 0;
        int count = 0;
        for (CartItem item : items) {
            ProductVariant variant = item.getVariant();
            Product product = variant.getProduct();
            long lineTotal = variant.getPrice() * item.getQuantity();
            subtotal += lineTotal;
            count += item.getQuantity();
            int available = Math.max(variant.getAvailableStock(), 0);
            boolean active = variant.isActive() && product.isActive();
            if (!active) {
                issues.add(product.getName() + " is no longer available. Remove it to continue.");
            } else if (available <= 0) {
                issues.add(product.getName() + " is out of stock. Remove it to continue.");
            } else if (available < item.getQuantity()) {
                issues.add("Only " + available + " unit(s) of " + product.getName()
                        + " remain. Reduce the quantity to continue.");
            }
            Map<String, String> options = new LinkedHashMap<>();
            variant.getOptionValues().forEach(ov ->
                    options.put(ov.getAttribute().getKey(), ov.getValue()));
            itemViews.add(new CartItemView(item.getId(), variant.getId(), product.getId(),
                    product.getSlug(), product.getName(), product.getBrand(),
                    storageService.url(variant.getImageUrl() != null
                            ? variant.getImageUrl() : product.getPrimaryImageUrl()),
                    options, variant.getPrice(), variant.getMrp(), item.getQuantity(), lineTotal,
                    available, available > 0 && active, active, product.effectiveTaxRate()));
            taxIncluded += includedTax(lineTotal, product.effectiveTaxRate());
        }
        long discount = 0;
        boolean freeShippingCoupon = false;
        MarketingDtosCoupon couponView = null;
        String couponInvalid = null;
        if (cart.getCouponCode() != null) {
            try {
                CouponApplication application = couponService.validate(cart.getCouponCode(),
                        cart.getUser() == null ? null : cart.getUser().getId(), subtotal, couponLines(cart));
                discount = application.discount();
                freeShippingCoupon = application.freeShipping();
                couponView = new MarketingDtosCoupon(application.coupon().getCode(),
                        application.coupon().getTitle(), discount, freeShippingCoupon,
                        application.coupon().getTitle() + " applied.");
            } catch (ApiException ex) {
                couponInvalid = ex.getMessage();
            }
        }
        long discounted = Math.max(subtotal - discount, 0);
        boolean freeShipping = freeShippingCoupon || discounted >= settings.getFreeShippingThreshold();
        long shipping = freeShipping || items.isEmpty() ? 0 : settings.getStandardShippingFee();
        // Recalculate included tax after allocating discount proportionally for a realistic estimate.
        if (discount > 0 && subtotal > 0) {
            taxIncluded = 0;
            for (CartItem item : items) {
                long line = item.getVariant().getPrice() * item.getQuantity();
                long share = Math.round(line * (discount / (double) subtotal));
                long discountedLine = Math.max(line - share, 0);
                taxIncluded += includedTax(discountedLine,
                        item.getVariant().getProduct().effectiveTaxRate());
            }
        }
        long total = discounted + shipping;
        return new CartView(cart.getUser() == null ? cart.getGuestToken() : null,
                Math.min(count, 99), itemViews, subtotal, discount, shipping, taxIncluded, total,
                freeShipping, settings.getFreeShippingThreshold(), couponView, couponInvalid,
                issues, message);
    }

    public long subtotal(Cart cart) {
        return cart.getItems().stream()
                .mapToLong(i -> i.getVariant().getPrice() * i.getQuantity()).sum();
    }

    public List<CouponLine> couponLines(Cart cart) {
        List<CouponLine> lines = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            lines.add(new CouponLine(item.getVariant().getProduct().getId(),
                    item.getVariant().getProduct().getCategory().getId(),
                    item.getVariant().getPrice() * item.getQuantity()));
        }
        return lines;
    }

    public static long includedTax(long amount, int rate) {
        if (rate <= 0) {
            return 0;
        }
        return Math.round(amount * (rate / (100.0 + rate)));
    }

    private void touch(Cart cart) {
        cart.setUpdatedAt(java.time.Instant.now());
    }
}
