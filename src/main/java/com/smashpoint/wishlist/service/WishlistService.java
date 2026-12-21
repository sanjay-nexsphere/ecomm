package com.smashpoint.wishlist.service;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.common.ApiException;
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
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface WishlistService {

    public List<WishlistEntry> list(AuthUser auth);

    public List<Long> ids(AuthUser auth);

    public ToggleResponse toggle(AuthUser auth, Long productId);

    public void addMany(AuthUser auth, List<Long> productIds);

    public void remove(AuthUser auth, Long productId);

    public StockAlertView subscribeStockAlert(AuthUser auth, Long variantId);

    public List<StockAlertView> myStockAlerts(AuthUser auth);

    public void unsubscribeStockAlert(AuthUser auth, Long variantId);
}
