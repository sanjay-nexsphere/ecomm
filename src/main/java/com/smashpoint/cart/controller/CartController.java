package com.smashpoint.cart.controller;

import com.smashpoint.cart.beans.*;
import com.smashpoint.cart.beans.AddItemRequest;
import com.smashpoint.cart.beans.CartView;
import com.smashpoint.cart.beans.CouponCodeRequest;
import com.smashpoint.cart.beans.UpdateQuantityRequest;
import com.smashpoint.cart.entities.*;
import com.smashpoint.cart.repository.*;
import com.smashpoint.cart.service.*;
import com.smashpoint.cart.service.CartService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<CartView> cart(@RequestHeader(value = "X-Cart-Token", required = false) String cartToken) {
        AuthUser auth = currentUserService.currentOrNull();
        return ResponseEntity.ok(cartService.viewCurrent(auth, cartToken));
    }

    @PostMapping("/items")
    public ResponseEntity<CartView> addItem(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken,
            @Valid @RequestBody AddItemRequest request) {
        CartView cart = cartService.addItem(currentUserService.currentOrNull(), cartToken,
                request.variantId(), request.quantity());
        return ResponseEntity.ok(cart);
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartView> updateItem(
            @PathVariable Long itemId,
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken,
            @Valid @RequestBody UpdateQuantityRequest request) {
        CartView cart = cartService.updateItem(currentUserService.currentOrNull(), cartToken, itemId, request.quantity());
        return ResponseEntity.ok(cart);
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartView> removeItem(
            @PathVariable Long itemId,
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken) {
        CartView cart = cartService.removeItem(currentUserService.currentOrNull(), cartToken, itemId);
        return ResponseEntity.ok(cart);
    }

    @PostMapping("/coupon")
    public ResponseEntity<CartView> applyCoupon(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken,
            @Valid @RequestBody CouponCodeRequest request) {
        CartView cart = cartService.applyCoupon(currentUserService.currentOrNull(), cartToken, request.code());
        return ResponseEntity.ok(cart);
    }

    @DeleteMapping("/coupon")
    public ResponseEntity<CartView> removeCoupon(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken) {
        CartView cart = cartService.removeCoupon(currentUserService.currentOrNull(), cartToken);
        return ResponseEntity.ok(cart);
    }

    @PostMapping("/merge")
    public ResponseEntity<CartView> merge(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken) {
        CartView cart = cartService.merge(currentUserService.requireCustomer(), cartToken);
        return ResponseEntity.ok(cart);
    }
}
