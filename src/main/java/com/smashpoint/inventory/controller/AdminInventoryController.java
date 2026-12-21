package com.smashpoint.inventory.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.beans.AdjustmentRequest;
import com.smashpoint.inventory.beans.MovementView;
import com.smashpoint.inventory.beans.StockRow;
import com.smashpoint.inventory.beans.WarehouseRequest;
import com.smashpoint.inventory.beans.WarehouseView;
import com.smashpoint.inventory.entities.*;
import com.smashpoint.inventory.repository.*;
import com.smashpoint.inventory.service.*;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('INVENTORY_STAFF','SUPER_ADMIN')")
public class AdminInventoryController {

    private final InventoryService inventoryService;
    private final CurrentUserService currentUserService;

    @GetMapping("/inventory")
    public ResponseEntity<List<StockRow>> rows(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(defaultValue = "false") boolean lowOnly) {
        return ResponseEntity.ok(inventoryService.rows(q, warehouseId, lowOnly));
    }

    @GetMapping("/inventory/low-stock")
    public ResponseEntity<List<StockRow>> lowStock() {
        return ResponseEntity.ok(inventoryService.lowStockRows());
    }

    @GetMapping("/inventory/variant/{variantId}")
    public ResponseEntity<List<StockRow>> variantStock(@PathVariable Long variantId) {
        return ResponseEntity.ok(inventoryService.rowsForVariant(variantId));
    }

    @PostMapping("/inventory/adjust")
    public ResponseEntity<StockRow> adjust(@Valid @RequestBody AdjustmentRequest request) {
        String actor = currentUserService.currentOrNull() == null ? "staff"
                : currentUserService.currentOrNull().name();
        return ResponseEntity.ok(inventoryService.adjust(request.variantId(), request.warehouseId(),
                request.newOnHand(), request.note(), actor));
    }

    @GetMapping("/inventory/movements")
    public ResponseEntity<PagedResponse<MovementView>> movements(
            @RequestParam(required = false) Long variantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(PagedResponse.of(inventoryService.movements(variantId, page, size)));
    }

    @GetMapping("/warehouses")
    public ResponseEntity<List<WarehouseView>> warehouses() {
        return ResponseEntity.ok(inventoryService.warehouses());
    }

    @PostMapping("/warehouses")
    public ResponseEntity<WarehouseView> createWarehouse(
            @Valid @RequestBody WarehouseRequest request) {
        return ResponseEntity.ok(inventoryService.createWarehouse(request));
    }

    @PutMapping("/warehouses/{id}")
    public ResponseEntity<WarehouseView> updateWarehouse(
            @PathVariable Long id, @Valid @RequestBody WarehouseRequest request) {
        return ResponseEntity.ok(inventoryService.updateWarehouse(id, request));
    }

    @DeleteMapping("/warehouses/{id}")
    public ResponseEntity<Map<String, String>> deactivateWarehouse(@PathVariable Long id) {
        inventoryService.deactivateWarehouse(id);
        return ResponseEntity.ok(Map.of("message", "Warehouse deactivated."));
    }
}
