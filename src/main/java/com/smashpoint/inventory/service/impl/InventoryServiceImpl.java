package com.smashpoint.inventory.service.impl;

import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.service.PricingService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.StorageService;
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
import com.smashpoint.inventory.service.*;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.wishlist.entities.StockAlert;
import com.smashpoint.wishlist.repository.StockAlertRepository;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductVariantRepository variantRepository;
    private final StockMovementRepository movementRepository;
    private final StockAlertRepository stockAlertRepository;
    private final NotificationService notificationService;
    private final PricingService pricingService;
    private final StorageService storageService;

    /**
     * Reserves units atomically. The conditional UPDATE guarantees two shoppers cannot buy
     * the same last unit even under concurrency.
     */
    @Transactional
    public Reservation reserve(Long variantId, int quantity, Long preferredWarehouseId,
                                             String referenceType, String referenceId) {
        if (quantity <= 0) {
            throw ApiException.badRequest("Quantity must be greater than zero.");
        }
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Product variant not found."));
        if (!variant.isActive() || !variant.getProduct().isActive()) {
            throw ApiException.badRequest("That product is no longer available.");
        }
        List<Inventory> stocks = inventoryRepository.findByVariantId(variantId).stream()
                .sorted(Comparator
                        .comparing((Inventory i) -> !i.getWarehouse().getId().equals(preferredWarehouseId))
                        .thenComparingInt(i -> i.getWarehouse().getPriority())
                        .thenComparing(Inventory::available, Comparator.reverseOrder()))
                .toList();
        long totalAvailable = stocks.stream().mapToLong(Inventory::available).sum();
        for (Inventory stock : stocks) {
            if (stock.available() < quantity) {
                continue;
            }
            int updated = inventoryRepository.tryReserve(stock.getId(), quantity);
            if (updated == 1) {
                StockValues values = stockValues(stock.getId());
                recordMovement(stock, StockMovementType.RESERVATION, quantity, values,
                        referenceType, referenceId, "Stock reserved", "system");
                syncVariant(variant);
                return new Reservation(stock.getId(), stock.getWarehouse().getId(),
                        variant.getId(), variant.getSku(), quantity);
            }
        }
        throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                "Only " + totalAvailable + " unit(s) of " + variant.getSku() + " are available.",
                java.util.Map.of("sku", variant.getSku(), "available", totalAvailable,
                        "requested", quantity));
    }

    @Transactional
    public void commitReservation(Reservation reservation, String referenceType,
                                  String referenceId) {
        int updated = inventoryRepository.commitReserved(reservation.inventoryId(), reservation.quantity());
        if (updated != 1) {
            throw ApiException.conflict("RESERVATION_INVALID",
                    "The stock reservation could not be completed. Please contact support.");
        }
        Inventory stock = inventoryRepository.findById(reservation.inventoryId())
                .orElseThrow(() -> ApiException.notFound("Inventory record missing."));
        StockValues values = stockValues(stock.getId());
        recordMovement(stock, StockMovementType.SALE, -reservation.quantity(), values,
                referenceType, referenceId, "Stock committed to order", "system");
        syncVariant(stock.getVariant());
    }

    @Transactional
    public void releaseReservation(Reservation reservation, String referenceType,
                                   String referenceId, String note) {
        int updated = inventoryRepository.releaseReserved(reservation.inventoryId(), reservation.quantity());
        if (updated != 1) {
            log.warn("Attempted to release invalid reservation {} qty {}", reservation.inventoryId(),
                    reservation.quantity());
            return;
        }
        Inventory stock = inventoryRepository.findById(reservation.inventoryId()).orElse(null);
        if (stock == null) {
            return;
        }
        StockValues values = stockValues(stock.getId());
        recordMovement(stock, StockMovementType.RELEASE, -reservation.quantity(), values,
                referenceType, referenceId, note, "system");
        syncVariant(stock.getVariant());
        notifyBackInStock(stock.getVariant());
    }

    @Transactional
    public StockRow adjust(Long variantId, Long warehouseId, int newOnHand, String note,
                                         String actor) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Product variant not found."));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> ApiException.notFound("Warehouse not found."));
        if (newOnHand < 0) {
            throw ApiException.badRequest("On-hand quantity cannot be negative.");
        }
        Inventory stock = inventoryRepository.findByVariantIdAndWarehouseId(variantId, warehouseId)
                .orElseGet(() -> {
                    Inventory created = new Inventory();
                    created.setVariant(variant);
                    created.setWarehouse(warehouse);
                    created.setOnHand(0);
                    created.setReserved(0);
                    return created;
                });
        if (newOnHand < stock.getReserved()) {
            throw ApiException.conflict("RESERVED_STOCK",
                    "On-hand cannot be below " + stock.getReserved() + " reserved units.");
        }
        int delta = newOnHand - stock.getOnHand();
        if (delta == 0) {
            return row(stock);
        }
        stock.setOnHand(newOnHand);
        inventoryRepository.save(stock);
        StockMovementType type = delta > 0 ? StockMovementType.RECEIPT : StockMovementType.ADJUSTMENT;
        recordMovement(stock, type, delta, new StockValues(stock.getOnHand(), stock.getReserved()),
                "ADMIN", null, note == null ? "Manual stock adjustment" : note, actor);
        syncVariant(variant);
        if (delta > 0) {
            notifyBackInStock(variant);
        }
        return row(stock);
    }

    @Transactional
    public void restock(ProductVariant variant, Long warehouseId, int quantity, String referenceType,
                        String referenceId, String note, String actor) {
        if (quantity <= 0) {
            return;
        }
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> ApiException.notFound("Warehouse not found."));
        Inventory stock = inventoryRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouseId)
                .orElseGet(() -> {
                    Inventory created = new Inventory();
                    created.setVariant(variant);
                    created.setWarehouse(warehouse);
                    created.setOnHand(0);
                    created.setReserved(0);
                    return inventoryRepository.save(created);
                });
        stock.setOnHand(stock.getOnHand() + quantity);
        inventoryRepository.save(stock);
        recordMovement(stock, StockMovementType.RETURN, quantity,
                new StockValues(stock.getOnHand(), stock.getReserved()),
                referenceType, referenceId, note, actor);
        syncVariant(variant);
        notifyBackInStock(variant);
    }

    @Transactional
    public void seedStock(ProductVariant variant, Warehouse warehouse, int quantity) {
        Inventory stock = inventoryRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId())
                .orElseGet(() -> {
                    Inventory created = new Inventory();
                    created.setVariant(variant);
                    created.setWarehouse(warehouse);
                    return created;
                });
        stock.setOnHand(quantity);
        stock.setReserved(0);
        inventoryRepository.save(stock);
        recordMovement(stock, StockMovementType.RECEIPT, quantity,
                new StockValues(quantity, 0), "SEED", null, "Opening stock", "system");
        syncVariant(variant);
    }

    @Transactional(readOnly = true)
    public List<StockRow> rows(String q, Long warehouseId, boolean lowOnly) {
        return inventoryRepository.search(q, warehouseId, lowOnly).stream().map(this::row).toList();
    }

    @Transactional(readOnly = true)
    public List<StockRow> lowStockRows() {
        return inventoryRepository.findLowStock().stream().map(this::row).toList();
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<MovementView> movements(Long variantId,
                                                                                     int page, int size) {
        var pageable = org.springframework.data.domain.PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), 100));
        return movementRepository.search(variantId, pageable).map(this::movementView);
    }

    @Transactional(readOnly = true)
    public List<StockRow> rowsForVariant(Long variantId) {
        return inventoryRepository.findByVariantId(variantId).stream().map(this::row).toList();
    }

    @Transactional(readOnly = true)
    public List<WarehouseView> warehouses() {
        return warehouseRepository.findAll(org.springframework.data.domain.Sort.by("priority").ascending())
                .stream().map(this::warehouseView).toList();
    }

    @Transactional
    public WarehouseView createWarehouse(WarehouseRequest request) {
        if (warehouseRepository.existsByCodeIgnoreCase(request.code().trim())) {
            throw ApiException.conflict("WAREHOUSE_CODE_TAKEN", "That warehouse code is already in use.");
        }
        Warehouse warehouse = new Warehouse();
        applyWarehouse(warehouse, request);
        warehouseRepository.save(warehouse);
        return warehouseView(warehouse);
    }

    @Transactional
    public WarehouseView updateWarehouse(Long id, WarehouseRequest request) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Warehouse not found."));
        if (!warehouse.getCode().equalsIgnoreCase(request.code().trim())
                && warehouseRepository.existsByCodeIgnoreCase(request.code().trim())) {
            throw ApiException.conflict("WAREHOUSE_CODE_TAKEN", "That warehouse code is already in use.");
        }
        applyWarehouse(warehouse, request);
        warehouseRepository.save(warehouse);
        return warehouseView(warehouse);
    }

    @Transactional
    public void deactivateWarehouse(Long id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Warehouse not found."));
        warehouse.setActive(false);
        warehouseRepository.save(warehouse);
    }

    private void applyWarehouse(Warehouse warehouse, WarehouseRequest request) {
        warehouse.setCode(request.code().trim().toUpperCase());
        warehouse.setName(request.name().trim());
        warehouse.setAddressLine(request.addressLine());
        warehouse.setCity(request.city());
        warehouse.setState(request.state());
        warehouse.setPincode(request.pincode());
        warehouse.setPhone(request.phone());
        if (request.active() != null) {
            warehouse.setActive(request.active());
        }
        if (request.priority() != null) {
            warehouse.setPriority(request.priority());
        }
    }

    private WarehouseView warehouseView(Warehouse warehouse) {
        return new WarehouseView(warehouse.getId(), warehouse.getCode(), warehouse.getName(),
                warehouse.getAddressLine(), warehouse.getCity(), warehouse.getState(), warehouse.getPincode(),
                warehouse.getPhone(), warehouse.isActive(), warehouse.getPriority());
    }

    @Transactional
    public void syncVariant(ProductVariant variant) {
        // Bulk reservation updates clear the persistence context, so the caller's variant may
        // be detached. Re-load it (and its lazy product graph) inside the active transaction
        // before touching the denormalised stock and price aggregates.
        ProductVariant managed = variantRepository.findById(variant.getId())
                .orElseThrow(() -> ApiException.notFound("Product variant not found."));
        long available = inventoryRepository.availableForVariant(managed.getId());
        managed.setAvailableStock((int) Math.max(available, 0));
        variantRepository.save(managed);
        pricingService.recalculateProduct(managed.getProduct());
    }

    private StockValues stockValues(Long inventoryId) {
        Object[] values = inventoryRepository.currentValues(inventoryId);
        if (values == null) {
            return new StockValues(0, 0);
        }
        Object[] row = values.getClass().isArray() && values[0] instanceof Object[]
                ? (Object[]) values[0] : values;
        return new StockValues(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
    }

    private void recordMovement(Inventory stock, StockMovementType type, int quantity, StockValues values,
                                String referenceType, String referenceId, String note, String actor) {
        StockMovement movement = new StockMovement();
        movement.setVariant(stock.getVariant());
        movement.setWarehouse(stock.getWarehouse());
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setOnHandAfter(values.onHand());
        movement.setReservedAfter(values.reserved());
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setNote(note);
        movement.setActor(actor);
        movementRepository.save(movement);
    }

    private void notifyBackInStock(ProductVariant variant) {
        if (variant.getAvailableStock() <= 0) {
            return;
        }
        List<StockAlert> alerts = stockAlertRepository.findByVariantIdAndNotifiedFalse(variant.getId());
        for (StockAlert alert : alerts) {
            var product = variant.getProduct();
            String contact = alert.getUser().getEmail() != null ? alert.getUser().getEmail()
                    : alert.getUser().getPhone();
            String message = "Good news — " + product.getName() + " (" + variant.getSku()
                    + ") is back in stock at SmashPoint. Order before it sells out again.";
            if (alert.getUser().getEmail() != null) {
                notificationService.sendEmail(NotificationTypes.STOCK_ALERT, alert.getUser().getEmail(),
                        NotificationVariables.of("customerName", alert.getUser().getName(),
                                "productName", product.getName(),
                                "sku", variant.getSku(),
                                "slug", product.getSlug()),
                        "STOCK_ALERT", String.valueOf(variant.getId()));
            }
            if (alert.getUser().getPhone() != null) {
                notificationService.sms(alert.getUser().getPhone(), message, "STOCK_ALERT",
                        String.valueOf(variant.getId()));
            }
            alert.setNotified(true);
            alert.setNotifiedAt(java.time.Instant.now());
            alert.setStatus("NOTIFIED");
            stockAlertRepository.save(alert);
            log.info("Sent back-in-stock alert to {} for {}", contact, variant.getSku());
        }
    }

    private StockRow row(Inventory stock) {
        int available = stock.available();
        return new StockRow(stock.getId(), stock.getVariant().getId(),
                stock.getVariant().getSku(), stock.getVariant().getProduct().getName(),
                stock.getVariant().getProduct().getSlug(), storageService.url(
                        stock.getVariant().getImageUrl() != null
                                ? stock.getVariant().getImageUrl()
                                : stock.getVariant().getProduct().getPrimaryImageUrl()),
                stock.getWarehouse().getId(), stock.getWarehouse().getName(), stock.getOnHand(),
                stock.getReserved(), available, stock.getLowStockThreshold(),
                available <= stock.getLowStockThreshold());
    }

    private MovementView movementView(StockMovement movement) {
        return new MovementView(movement.getId(), movement.getVariant().getId(),
                movement.getVariant().getSku(), movement.getVariant().getProduct().getName(),
                movement.getWarehouse().getId(), movement.getWarehouse().getName(), movement.getType().name(),
                movement.getQuantity(), movement.getOnHandAfter(), movement.getReservedAfter(),
                movement.getReferenceType(), movement.getReferenceId(), movement.getNote(),
                movement.getActor(), movement.getCreatedAt());
    }

    private record StockValues(int onHand, int reserved) {
    }
}
