package com.smashpoint.catalog.service;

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
import com.smashpoint.catalog.beans.VariantUpsertRequest;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.AttributeDefinition;
import com.smashpoint.catalog.entities.Category;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.entities.VariantAttributeValue;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.AttributeDefinitionRepository;
import com.smashpoint.catalog.repository.CategoryRepository;
import com.smashpoint.catalog.repository.PriceHistoryRepository;
import com.smashpoint.catalog.repository.ProductAttributeValueRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.repository.SaleScheduleRepository;
import com.smashpoint.catalog.repository.VariantAttributeValueRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.SlugUtils;
import com.smashpoint.content.beans.PageRequest;
import com.smashpoint.inventory.entities.Inventory;
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.repository.InventoryRepository;
import com.smashpoint.inventory.repository.WarehouseRepository;
import com.smashpoint.security.CurrentUserService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface AdminCatalogService {

    public CategoryDetail createCategory(CategoryUpsertRequest request);

    public CategoryDetail updateCategory(Long id, CategoryUpsertRequest request);

    public void deleteCategory(Long id);

    public List<CategoryDetail> adminCategories();

    public AttributeDefinitionDto addAttribute(Long categoryId, AttributeUpsertRequest request);

    public AttributeDefinitionDto updateAttribute(Long id, AttributeUpsertRequest request);

    public void deleteAttribute(Long id);

    public org.springframework.data.domain.Page<ProductSummary> products( String q, Long categoryId, Boolean active, int page, int size);

    public ProductDetail product(Long id);

    public ProductDetail createProduct(ProductUpsertRequest request);

    public ProductDetail updateProduct(Long id, ProductUpsertRequest request);

    public void deleteProduct(Long id);

    public ProductDetail updateVariantPrice(Long variantId, VariantPriceRequest request);

    public List<PriceHistoryView> priceHistory(Long variantId);

    public List<SaleScheduleView> schedules(Long variantId);

    public SaleScheduleView createSchedule(Long variantId, SaleScheduleRequest request);

    public SaleScheduleView cancelSchedule(Long scheduleId);
}
