package com.smashpoint.inventory.service;

import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.service.PricingService;
import com.smashpoint.common.ApiException;
import com.smashpoint.content.beans.PageRequest;
import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.beans.MovementView;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.beans.StockRow;
import com.smashpoint.inventory.beans.WarehouseRequest;
import com.smashpoint.inventory.beans.WarehouseView;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.entities.*;
import com.smashpoint.inventory.entities.Inventory;
import com.smashpoint.inventory.entities.StockMovement;
import com.smashpoint.inventory.entities.StockMovementType;
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.repository.*;
import com.smashpoint.inventory.repository.InventoryRepository;
import com.smashpoint.inventory.repository.StockMovementRepository;
import com.smashpoint.inventory.repository.WarehouseRepository;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.wishlist.entities.StockAlert;
import com.smashpoint.wishlist.repository.StockAlertRepository;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface InventoryService {

    public Reservation reserve(Long variantId, int quantity, Long preferredWarehouseId, String referenceType, String referenceId);

    public void commitReservation(Reservation reservation, String referenceType, String referenceId);

    public void releaseReservation(Reservation reservation, String referenceType, String referenceId, String note);

    public StockRow adjust(Long variantId, Long warehouseId, int newOnHand, String note, String actor);

    public void restock(ProductVariant variant, Long warehouseId, int quantity, String referenceType, String referenceId, String note, String actor);

    public void seedStock(ProductVariant variant, Warehouse warehouse, int quantity);

    public List<StockRow> rows(String q, Long warehouseId, boolean lowOnly);

    public List<StockRow> lowStockRows();

    public org.springframework.data.domain.Page<MovementView> movements(Long variantId, int page, int size);

    public List<StockRow> rowsForVariant(Long variantId);

    public List<WarehouseView> warehouses();

    public WarehouseView createWarehouse(WarehouseRequest request);

    public WarehouseView updateWarehouse(Long id, WarehouseRequest request);

    public void deactivateWarehouse(Long id);

    public void syncVariant(ProductVariant variant);
}
