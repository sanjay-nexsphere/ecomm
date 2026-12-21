package com.smashpoint.wishlist.controller;

import com.smashpoint.security.CurrentUserService;
import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.beans.StockAlertView;
import com.smashpoint.wishlist.beans.ToggleResponse;
import com.smashpoint.wishlist.beans.WishlistEntry;
import com.smashpoint.wishlist.beans.WishlistSyncRequest;
import com.smashpoint.wishlist.entities.*;
import com.smashpoint.wishlist.repository.*;
import com.smashpoint.wishlist.service.*;
import com.smashpoint.wishlist.service.WishlistService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<List<WishlistEntry>> list() {
        return ResponseEntity.ok(wishlistService.list(currentUserService.requireCustomer()));
    }

    @GetMapping("/ids")
    public ResponseEntity<List<Long>> ids() {
        return ResponseEntity.ok(wishlistService.ids(currentUserService.requireCustomer()));
    }

    @PostMapping("/{productId}/toggle")
    public ResponseEntity<ToggleResponse> toggle(@PathVariable Long productId) {
        return ResponseEntity.ok(wishlistService.toggle(currentUserService.requireCustomer(), productId));
    }

    @PostMapping("/sync")
    public ResponseEntity<Void> sync(@Valid @RequestBody WishlistSyncRequest request) {
        wishlistService.addMany(currentUserService.requireCustomer(), request.productIds());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> remove(@PathVariable Long productId) {
        wishlistService.remove(currentUserService.requireCustomer(), productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stock-alerts")
    public ResponseEntity<List<StockAlertView>> stockAlerts() {
        return ResponseEntity.ok(wishlistService.myStockAlerts(currentUserService.requireCustomer()));
    }

    @PostMapping("/stock-alerts/{variantId}")
    public ResponseEntity<StockAlertView> subscribe(@PathVariable Long variantId) {
        return ResponseEntity.ok(wishlistService.subscribeStockAlert(currentUserService.requireCustomer(), variantId));
    }

    @DeleteMapping("/stock-alerts/{variantId}")
    public ResponseEntity<Void> unsubscribe(@PathVariable Long variantId) {
        wishlistService.unsubscribeStockAlert(currentUserService.requireCustomer(), variantId);
        return ResponseEntity.noContent().build();
    }
}
