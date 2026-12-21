package com.smashpoint.catalog.controller;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.beans.AttributeDefinitionDto;
import com.smashpoint.catalog.beans.AttributeUpsertRequest;
import com.smashpoint.catalog.beans.CategoryDetail;
import com.smashpoint.catalog.beans.CategoryUpsertRequest;
import com.smashpoint.catalog.beans.PriceHistoryView;
import com.smashpoint.catalog.beans.ProductDetail;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.catalog.beans.ProductUpsertRequest;
import com.smashpoint.catalog.beans.SaleScheduleRequest;
import com.smashpoint.catalog.beans.SaleScheduleView;
import com.smashpoint.catalog.beans.VariantPriceRequest;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.AdminCatalogService;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.common.PagedResponse;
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
@PreAuthorize("hasAnyRole('CATALOGUE_MANAGER','SUPER_ADMIN')")
public class AdminCatalogController {

    private final AdminCatalogService adminCatalogService;
    private final CatalogService catalogService;

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDetail>> categories() {
        return ResponseEntity.ok(adminCatalogService.adminCategories());
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDetail> createCategory(@Valid @RequestBody CategoryUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<CategoryDetail> updateCategory(@PathVariable Long id,
                                                     @Valid @RequestBody CategoryUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Map<String, String>> deleteCategory(@PathVariable Long id) {
        adminCatalogService.deleteCategory(id);
        return ResponseEntity.ok(Map.of("message", "Category deleted."));
    }

    @PostMapping("/categories/{id}/attributes")
    public ResponseEntity<AttributeDefinitionDto> addAttribute(
            @PathVariable Long id, @Valid @RequestBody AttributeUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.addAttribute(id, request));
    }

    @PutMapping("/attributes/{id}")
    public ResponseEntity<AttributeDefinitionDto> updateAttribute(
            @PathVariable Long id, @Valid @RequestBody AttributeUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.updateAttribute(id, request));
    }

    @DeleteMapping("/attributes/{id}")
    public ResponseEntity<Map<String, String>> deleteAttribute(@PathVariable Long id) {
        adminCatalogService.deleteAttribute(id);
        return ResponseEntity.ok(Map.of("message", "Attribute deleted."));
    }

    @GetMapping("/products")
    public ResponseEntity<PagedResponse<ProductSummary>> products(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(PagedResponse.of(adminCatalogService.products(q, categoryId, active, page, size)));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductDetail> product(@PathVariable Long id) {
        return ResponseEntity.ok(adminCatalogService.product(id));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductDetail> createProduct(@Valid @RequestBody ProductUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.createProduct(request));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductDetail> updateProduct(@PathVariable Long id,
                                                   @Valid @RequestBody ProductUpsertRequest request) {
        return ResponseEntity.ok(adminCatalogService.updateProduct(id, request));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(@PathVariable Long id) {
        adminCatalogService.deleteProduct(id);
        return ResponseEntity.ok(Map.of("message", "Product deactivated."));
    }

    @PutMapping("/variants/{variantId}/price")
    public ResponseEntity<ProductDetail> updatePrice(
            @PathVariable Long variantId,
            @Valid @RequestBody VariantPriceRequest request) {
        return ResponseEntity.ok(adminCatalogService.updateVariantPrice(variantId, request));
    }

    @GetMapping("/variants/{variantId}/price-history")
    public ResponseEntity<List<PriceHistoryView>> priceHistory(@PathVariable Long variantId) {
        return ResponseEntity.ok(adminCatalogService.priceHistory(variantId));
    }

    @GetMapping("/variants/{variantId}/schedules")
    public ResponseEntity<List<SaleScheduleView>> schedules(@PathVariable Long variantId) {
        return ResponseEntity.ok(adminCatalogService.schedules(variantId));
    }

    @PostMapping("/variants/{variantId}/schedules")
    public ResponseEntity<SaleScheduleView> createSchedule(
            @PathVariable Long variantId,
            @Valid @RequestBody SaleScheduleRequest request) {
        return ResponseEntity.ok(adminCatalogService.createSchedule(variantId, request));
    }

    @PostMapping("/schedules/{scheduleId}/cancel")
    public ResponseEntity<SaleScheduleView> cancelSchedule(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(adminCatalogService.cancelSchedule(scheduleId));
    }
}
