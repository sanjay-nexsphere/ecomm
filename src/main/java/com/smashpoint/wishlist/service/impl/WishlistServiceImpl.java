package com.smashpoint.wishlist.service.impl;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.StorageService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.wishlist.beans.*;
import com.smashpoint.wishlist.beans.StockAlertView;
import com.smashpoint.wishlist.beans.ToggleResponse;
import com.smashpoint.wishlist.beans.WishlistEntry;
import com.smashpoint.wishlist.controller.*;
import com.smashpoint.wishlist.entities.*;
import com.smashpoint.wishlist.entities.StockAlert;
import com.smashpoint.wishlist.entities.WishlistItem;
import com.smashpoint.wishlist.repository.*;
import com.smashpoint.wishlist.repository.StockAlertRepository;
import com.smashpoint.wishlist.repository.WishlistRepository;
import com.smashpoint.wishlist.service.*;
import com.smashpoint.wishlist.service.WishlistService;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final StockAlertRepository stockAlertRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;
    private final CatalogService catalogService;
    private final StorageService storageService;

    @Transactional(readOnly = true)
    public List<WishlistEntry> list(AuthUser auth) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(requireCustomer(auth)).stream()
                .map(item -> new WishlistEntry(item.getId(),
                        catalogService.summary(item.getProduct()), item.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> ids(AuthUser auth) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(requireCustomer(auth)).stream()
                .map(item -> item.getProduct().getId()).toList();
    }

    @Transactional
    public ToggleResponse toggle(AuthUser auth, Long productId) {
        Long userId = requireCustomer(auth);
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        WishlistItem existing = wishlistRepository.findByUserIdAndProductId(userId, productId).orElse(null);
        boolean wishlisted;
        if (existing != null) {
            wishlistRepository.delete(existing);
            wishlisted = false;
        } else {
            User user = userRepository.findActiveById(userId)
                    .orElseThrow(() -> ApiException.unauthorized("Your account is no longer available."));
            WishlistItem item = new WishlistItem();
            item.setUser(user);
            item.setProduct(product);
            wishlistRepository.save(item);
            wishlisted = true;
        }
        long count = wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId).size();
        return new ToggleResponse(wishlisted, count,
                wishlisted ? product.getName() + " saved to your wishlist."
                        : product.getName() + " removed from your wishlist.");
    }

    @Transactional
    public void addMany(AuthUser auth, List<Long> productIds) {
        Long userId = requireCustomer(auth);
        if (productIds == null || productIds.isEmpty()) {
            return;
        }
        User user = userRepository.findActiveById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Your account is no longer available."));
        for (Long productId : productIds.stream().distinct().limit(100).toList()) {
            if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
                continue;
            }
            productRepository.findById(productId).filter(Product::isActive).ifPresent(product -> {
                WishlistItem item = new WishlistItem();
                item.setUser(user);
                item.setProduct(product);
                wishlistRepository.save(item);
            });
        }
    }

    @Transactional
    public void remove(AuthUser auth, Long productId) {
        wishlistRepository.deleteByUserIdAndProductId(requireCustomer(auth), productId);
    }

    // ------------------------------------------------------------------ stock alerts

    @Transactional
    public StockAlertView subscribeStockAlert(AuthUser auth, Long variantId) {
        Long userId = requireCustomer(auth);
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Product variant not found."));
        if (!variant.isActive() || !variant.getProduct().isActive()) {
            throw ApiException.badRequest("This product is not available.");
        }
        StockAlert alert = stockAlertRepository
                .findByUserIdAndVariantIdAndNotifiedFalse(userId, variantId).orElse(null);
        if (alert == null) {
            User user = userRepository.findActiveById(userId)
                    .orElseThrow(() -> ApiException.unauthorized("Your account is no longer available."));
            alert = new StockAlert();
            alert.setUser(user);
            alert.setVariant(variant);
            alert.setStatus("WAITING");
            stockAlertRepository.save(alert);
        } else if (variant.getAvailableStock() > 0) {
            throw ApiException.conflict("IN_STOCK", "This variant is already in stock.");
        }
        return stockAlertView(alert);
    }

    @Transactional(readOnly = true)
    public List<StockAlertView> myStockAlerts(AuthUser auth) {
        return stockAlertRepository.findByUserIdOrderByCreatedAtDesc(requireCustomer(auth)).stream()
                .map(this::stockAlertView).toList();
    }

    @Transactional
    public void unsubscribeStockAlert(AuthUser auth, Long variantId) {
        Long userId = requireCustomer(auth);
        stockAlertRepository.findByUserIdAndVariantIdAndNotifiedFalse(userId, variantId)
                .ifPresent(stockAlertRepository::delete);
    }

    private StockAlertView stockAlertView(StockAlert alert) {
        ProductVariant variant = alert.getVariant();
        String options = variant.getOptionValues().stream()
                .map(v -> v.getAttribute().getLabel() + ": " + v.getValue())
                .reduce((a, b) -> a + " · " + b).orElse(null);
        return new StockAlertView(alert.getId(), variant.getId(), variant.getSku(),
                variant.getProduct().getId(), variant.getProduct().getSlug(),
                variant.getProduct().getName(), storageService.url(variant.getImageUrl() != null
                        ? variant.getImageUrl() : variant.getProduct().getPrimaryImageUrl()),
                options, variant.getAvailableStock() > 0, alert.isNotified(), alert.getStatus(),
                alert.getCreatedAt(), alert.getNotifiedAt());
    }

    private Long requireCustomer(AuthUser auth) {
        if (auth == null || auth.id() == null || auth.isGuest()) {
            throw ApiException.unauthorized("Please sign in to use your wishlist.");
        }
        return auth.id();
    }
}
