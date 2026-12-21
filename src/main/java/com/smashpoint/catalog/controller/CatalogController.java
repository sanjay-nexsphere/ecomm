package com.smashpoint.catalog.controller;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.beans.CategoryDetail;
import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.FiltersResponse;
import com.smashpoint.catalog.beans.ProductDetail;
import com.smashpoint.catalog.beans.ProductQuery;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Catalogue")
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/categories")
    public ResponseEntity<List<CategorySummary>> categories() {
        return ResponseEntity.ok(catalogService.categories());
    }

    @GetMapping("/categories/{slug}")
    public ResponseEntity<CategoryDetail> category(@PathVariable String slug) {
        return ResponseEntity.ok(catalogService.category(slug));
    }

    @GetMapping("/categories/{slug}/filters")
    public ResponseEntity<FiltersResponse> filters(@PathVariable String slug) {
        return ResponseEntity.ok(catalogService.filters(slug));
    }

    @GetMapping("/products")
    @Operation(summary = "Search and filter products. Prices are in paise.")
    public ResponseEntity<PagedResponse<ProductSummary>> products(
            @RequestParam(required = false) String category,
            @RequestParam(required = false, name = "q") String q,
            @RequestParam(required = false) List<String> brand,
            @RequestParam(required = false) List<String> origin,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) List<String> attr,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "false") boolean inStock,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        Map<String, List<String>> attributes = parseAttributes(attr);
        PagedResponse<ProductSummary> result = catalogService.products(new ProductQuery(category, q,
                brand == null ? List.of() : brand, origin == null ? List.of() : origin,
                minPrice, maxPrice, attributes, sort, inStock, page, size, false));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/products/suggest")
    public ResponseEntity<List<ProductSummary>> suggestions(@RequestParam String q) {
        return ResponseEntity.ok(catalogService.suggestions(q));
    }

    @GetMapping("/products/compare")
    public ResponseEntity<List<ProductDetail>> compare(@RequestParam String ids) {
        List<Long> parsed = new ArrayList<>();
        try {
            for (String value : ids.split(",")) {
                if (!value.isBlank()) {
                    parsed.add(Long.parseLong(value.trim()));
                }
            }
        } catch (NumberFormatException ex) {
            throw ApiException.badRequest("Compare ids must be a comma-separated list of product ids.");
        }
        return ResponseEntity.ok(catalogService.compare(parsed));
    }

    @GetMapping("/products/{slug}")
    public ResponseEntity<ProductDetail> product(@PathVariable String slug) {
        return ResponseEntity.ok(catalogService.product(slug));
    }

    @GetMapping("/products/{slug}/recommendations")
    public ResponseEntity<List<ProductSummary>> recommendations(@PathVariable String slug) {
        return ResponseEntity.ok(catalogService.recommendations(slug));
    }

    private Map<String, List<String>> parseAttributes(List<String> attr) {
        Map<String, List<String>> attributes = new LinkedHashMap<>();
        if (attr == null) {
            return attributes;
        }
        for (String raw : attr) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            int separator = raw.indexOf(':');
            if (separator <= 0) {
                throw ApiException.badRequest("Attribute filters must use key:value format.");
            }
            String key = raw.substring(0, separator).trim();
            String value = raw.substring(separator + 1).trim();
            if (!key.isBlank() && !value.isBlank()) {
                attributes.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
            }
        }
        return attributes;
    }
}
