package com.smashpoint.catalog.service.impl;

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
import com.smashpoint.catalog.entities.AttributeScope;
import com.smashpoint.catalog.entities.AttributeType;
import com.smashpoint.catalog.entities.Category;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.SaleSchedule;
import com.smashpoint.catalog.entities.Status;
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
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.AdminCatalogService;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.catalog.service.PricingService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.SlugUtils;
import com.smashpoint.common.StorageService;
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

@Service
@RequiredArgsConstructor
public class AdminCatalogServiceImpl implements AdminCatalogService {

    private final CategoryRepository categoryRepository;
    private final AttributeDefinitionRepository attributeRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductAttributeValueRepository productAttributeValueRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final SaleScheduleRepository saleScheduleRepository;
    private final InventoryRepository inventoryRepository;
    private final WarehouseRepository warehouseRepository;
    private final CatalogService catalogService;
    private final PricingService pricingService;
    private final CurrentUserService currentUserService;
    private final StorageService storageService;

    // ---------------------------------------------------------------- categories

    @Transactional
    public CategoryDetail createCategory(CategoryUpsertRequest request) {
        Category category = new Category();
        applyCategory(category, request);
        String slug = request.slug() == null || request.slug().isBlank()
                ? SlugUtils.uniqueSlug(request.name(), categoryRepository::existsBySlug)
                : uniqueSlugOrThrow(request.slug(), null);
        category.setSlug(slug);
        categoryRepository.save(category);
        return catalogService.categoryById(category.getId());
    }

    @Transactional
    public CategoryDetail updateCategory(Long id, CategoryUpsertRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        applyCategory(category, request);
        if (request.slug() != null && !request.slug().isBlank()) {
            category.setSlug(uniqueSlugOrThrow(request.slug(), id));
        }
        categoryRepository.save(category);
        return catalogService.categoryById(category.getId());
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        if (categoryRepository.countProducts(id) > 0) {
            throw ApiException.conflict("CATEGORY_IN_USE",
                    "This category has products. Deactivate it instead, or move its products first.");
        }
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public List<CategoryDetail> adminCategories() {
        return categoryRepository.findAll(org.springframework.data.domain.Sort.by("displayOrder").ascending())
                .stream().map(c -> catalogService.categoryById(c.getId())).toList();
    }

    @Transactional
    public AttributeDefinitionDto addAttribute(Long categoryId,
                                                           AttributeUpsertRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        String key = request.key().trim().toLowerCase(Locale.ROOT);
        if (attributeRepository.existsByCategoryIdAndKey(categoryId, key)) {
            throw ApiException.conflict("ATTRIBUTE_EXISTS", "An attribute with that key already exists.");
        }
        AttributeDefinition definition = new AttributeDefinition();
        definition.setCategory(category);
        applyAttribute(definition, request, key);
        attributeRepository.save(definition);
        return catalogService.attributeDto(definition);
    }

    @Transactional
    public AttributeDefinitionDto updateAttribute(Long id,
                                                              AttributeUpsertRequest request) {
        AttributeDefinition definition = attributeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Attribute not found."));
        String key = request.key().trim().toLowerCase(Locale.ROOT);
        if (attributeRepository.existsByCategoryIdAndKeyAndIdNot(definition.getCategory().getId(), key, id)) {
            throw ApiException.conflict("ATTRIBUTE_EXISTS", "An attribute with that key already exists.");
        }
        long values = productAttributeValueRepository.countByAttributeId(id)
                + variantAttributeValueRepository.countByAttributeId(id);
        if (values > 0 && (definition.getScope() != request.scope()
                || definition.getDataType() != request.dataType())) {
            throw ApiException.conflict("ATTRIBUTE_IN_USE",
                    "Scope or data type cannot change while products use this attribute.");
        }
        applyAttribute(definition, request, key);
        attributeRepository.save(definition);
        return catalogService.attributeDto(definition);
    }

    @Transactional
    public void deleteAttribute(Long id) {
        AttributeDefinition definition = attributeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Attribute not found."));
        long values = productAttributeValueRepository.countByAttributeId(id)
                + variantAttributeValueRepository.countByAttributeId(id);
        if (values > 0) {
            throw ApiException.conflict("ATTRIBUTE_IN_USE",
                    "Products still use this attribute. Remove its values before deleting it.");
        }
        attributeRepository.delete(definition);
    }

    // ---------------------------------------------------------------- products

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ProductSummary> products(
            String q, Long categoryId, Boolean active, int page, int size) {
        var pageable = org.springframework.data.domain.PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                org.springframework.data.domain.Sort.by("updatedAt").descending());
        return productRepository.adminSearch(q, categoryId, active, pageable)
                .map(catalogService::summary);
    }

    @Transactional(readOnly = true)
    public ProductDetail product(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        return catalogService.detail(product, true);
    }

    @Transactional
    public ProductDetail createProduct(ProductUpsertRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        Map<String, AttributeDefinition> definitions = definitions(category.getId());
        validateRequest(request, definitions, null);

        Product product = new Product();
        product.setCategory(category);
        product.setSellerId("SELF");
        applyProduct(product, request);
        String slug = request.slug() == null || request.slug().isBlank()
                ? SlugUtils.uniqueSlug(request.name(), productRepository::existsBySlug)
                : uniqueProductSlug(request.slug(), null);
        product.setSlug(slug);
        applyProductAttributes(product, request.attributes(), definitions);
        List<ProductVariant> created = applyVariants(product, request.variants(), definitions, null);
        productRepository.saveAndFlush(product);
        ensureInventoryRows(created);
        pricingService.recalculateProduct(product);
        return catalogService.detail(product, true);
    }

    @Transactional
    public ProductDetail updateProduct(Long id, ProductUpsertRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        Map<String, AttributeDefinition> definitions = definitions(category.getId());
        validateRequest(request, definitions, product);

        product.setCategory(category);
        applyProduct(product, request);
        if (request.slug() != null && !request.slug().isBlank()
                && !request.slug().equalsIgnoreCase(product.getSlug())) {
            product.setSlug(uniqueProductSlug(request.slug(), product.getId()));
        }
        applyProductAttributes(product, request.attributes(), definitions);
        List<ProductVariant> created = applyVariants(product, request.variants(), definitions, product);
        productRepository.saveAndFlush(product);
        ensureInventoryRows(created);
        pricingService.recalculateProduct(product);
        return catalogService.detail(product, true);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public ProductDetail updateVariantPrice(Long variantId, VariantPriceRequest request) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Variant not found."));
        if (request.price() > request.mrp()) {
            throw ApiException.badRequest("Selling price cannot be greater than MRP.");
        }
        long oldPrice = variant.getPrice();
        long oldMrp = variant.getMrp();
        pricingService.cancelPendingSchedules(variant);
        variant.setPrice(request.price());
        variant.setBasePrice(request.price());
        variant.setMrp(request.mrp());
        variantRepository.save(variant);
        pricingService.recordChange(variant, oldPrice, oldMrp, actor(),
                request.reason() == null ? "Manual price update" : request.reason());
        pricingService.recalculateProduct(variant.getProduct());
        return catalogService.detail(variant.getProduct(), true);
    }

    @Transactional(readOnly = true)
    public List<PriceHistoryView> priceHistory(Long variantId) {
        if (!variantRepository.existsById(variantId)) {
            throw ApiException.notFound("Variant not found.");
        }
        return priceHistoryRepository.findTop30ByVariantIdOrderByCreatedAtDesc(variantId).stream()
                .map(h -> new PriceHistoryView(h.getId(), h.getOldPrice(), h.getNewPrice(),
                        h.getOldMrp(), h.getNewMrp(), h.getChangedBy(), h.getReason(), h.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SaleScheduleView> schedules(Long variantId) {
        if (!variantRepository.existsById(variantId)) {
            throw ApiException.notFound("Variant not found.");
        }
        return saleScheduleRepository.findByVariantIdOrderByCreatedAtDesc(variantId).stream()
                .map(pricingService::scheduleView).toList();
    }

    @Transactional
    public SaleScheduleView createSchedule(Long variantId,
                                                       SaleScheduleRequest request) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> ApiException.notFound("Variant not found."));
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw ApiException.badRequest("The sale end must be after its start.");
        }
        if (request.endsAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("The sale end must be in the future.");
        }
        if (request.salePrice() > variant.getMrp()) {
            throw ApiException.badRequest("Sale price cannot be greater than MRP.");
        }
        SaleSchedule schedule = new SaleSchedule();
        schedule.setVariant(variant);
        schedule.setSalePrice(request.salePrice());
        schedule.setStartsAt(request.startsAt());
        schedule.setEndsAt(request.endsAt());
        schedule.setCreatedBy(actor());
        schedule.setStatus(Status.SCHEDULED);
        saleScheduleRepository.save(schedule);
        if (!schedule.getStartsAt().isAfter(Instant.now())) {
            pricingService.applySchedule(schedule);
        }
        return pricingService.scheduleView(schedule);
    }

    @Transactional
    public SaleScheduleView cancelSchedule(Long scheduleId) {
        SaleSchedule schedule = saleScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> ApiException.notFound("Sale schedule not found."));
        if (schedule.getStatus() == Status.ENDED
                || schedule.getStatus() == Status.CANCELLED) {
            throw ApiException.badRequest("That schedule has already finished.");
        }
        pricingService.cancelSchedule(schedule, true);
        return pricingService.scheduleView(schedule);
    }

    // ---------------------------------------------------------------- helpers

    private void applyCategory(Category category, CategoryUpsertRequest request) {
        category.setName(request.name().trim());
        category.setTagline(request.tagline());
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        if (request.accentColor() != null && !request.accentColor().isBlank()) {
            category.setAccentColor(request.accentColor());
        }
        if (request.taxRate() != null) {
            category.setTaxRate(request.taxRate());
        }
        category.setHsnCode(request.hsnCode());
        if (request.returnWindowDays() != null) {
            category.setReturnWindowDays(request.returnWindowDays());
        }
        if (request.warrantyMonths() != null) {
            category.setWarrantyMonths(request.warrantyMonths());
        }
        category.setReturnPolicy(request.returnPolicy());
        category.setSizeChart(request.sizeChart());
        category.setMetaTitle(request.metaTitle());
        category.setMetaDescription(request.metaDescription());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        if (request.displayOrder() != null) {
            category.setDisplayOrder(request.displayOrder());
        }
    }

    private void applyAttribute(AttributeDefinition definition, AttributeUpsertRequest request,
                                String key) {
        definition.setKey(key);
        definition.setLabel(request.label().trim());
        definition.setHelpText(request.helpText());
        definition.setDataType(request.dataType());
        definition.setScope(request.scope());
        definition.setUnit(request.unit());
        if (request.dataType() == AttributeType.ENUM) {
            List<String> options = request.options() == null ? List.of()
                    : request.options().stream().filter(Objects::nonNull).map(String::trim)
                    .filter(s -> !s.isBlank()).distinct().toList();
            if (options.isEmpty()) {
                throw ApiException.badRequest("Add at least one option for an enumerated attribute.");
            }
            definition.setOptions(new ArrayList<>(options));
        } else {
            definition.getOptions().clear();
        }
        if (request.filterable() != null) {
            definition.setFilterable(request.filterable());
        }
        if (request.comparable() != null) {
            definition.setComparable(request.comparable());
        }
        if (request.required() != null) {
            definition.setRequired(request.required());
        }
        if (request.displayOrder() != null) {
            definition.setDisplayOrder(request.displayOrder());
        }
    }

    private void applyProduct(Product product, ProductUpsertRequest request) {
        product.setName(request.name().trim());
        product.setBrand(request.brand().trim());
        product.setDescription(request.description());
        product.setHighlights(request.highlights() == null ? new ArrayList<>()
                : new ArrayList<>(request.highlights().stream().filter(Objects::nonNull).map(String::trim)
                .filter(s -> !s.isBlank()).toList()));
        product.setImages(normalizeMedia(request.images()));
        product.setVideos(normalizeMedia(request.videos()));
        String primary = storageService.normalizeKey(request.primaryImageUrl());
        if ((primary == null || primary.isBlank()) && !product.getImages().isEmpty()) {
            primary = product.getImages().get(0);
        }
        product.setPrimaryImageUrl(primary);
        product.setCountryOfOrigin(request.countryOfOrigin() == null || request.countryOfOrigin().isBlank()
                ? "India" : request.countryOfOrigin().trim());
        product.setHsnCode(request.hsnCode());
        product.setTaxRateOverride(request.taxRateOverride());
        product.setReturnWindowDaysOverride(request.returnWindowDaysOverride());
        product.setWarrantyMonthsOverride(request.warrantyMonthsOverride());
        product.setNetQuantity(request.netQuantity());
        product.setPackagedBy(request.packagedBy());
        product.setMarketedBy(request.marketedBy());
        product.setConsumerCare(request.consumerCare());
        product.setBisNote(request.bisNote());
        if (request.bisCertified() != null) {
            product.setBisCertified(request.bisCertified());
        }
        if (request.active() != null) {
            product.setActive(request.active());
        }
        if (request.featured() != null) {
            product.setFeatured(request.featured());
        }
        if (request.bestSeller() != null) {
            product.setBestSeller(request.bestSeller());
        }
        product.setMetaTitle(request.metaTitle());
        product.setMetaDescription(request.metaDescription());
    }

    private List<String> normalizeMedia(List<String> values) {
        List<String> normalized = new ArrayList<>();
        if (values == null) {
            return normalized;
        }
        values.stream().filter(Objects::nonNull)
                .map(storageService::normalizeKey)
                .filter(value -> value != null && !value.isBlank())
                .forEach(normalized::add);
        return normalized;
    }

    private void applyProductAttributes(Product product, Map<String, String> values,
                                        Map<String, AttributeDefinition> definitions) {
        if (values != null) {
            for (String key : values.keySet()) {
                AttributeDefinition definition = definitions.get(key);
                if (definition == null || definition.getScope() != AttributeScope.PRODUCT) {
                    throw ApiException.badRequest("Unknown product attribute: " + key);
                }
            }
        }
        Map<Long, ProductAttributeValue> existing = new HashMap<>();
        for (ProductAttributeValue value : product.getAttributeValues()) {
            existing.put(value.getAttribute().getId(), value);
        }
        Set<Long> retained = new HashSet<>();
        if (values != null) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getValue() == null || entry.getValue().isBlank()) {
                    continue;
                }
                AttributeDefinition definition = definitions.get(entry.getKey());
                ProductAttributeValue value = existing.get(definition.getId());
                if (value == null) {
                    value = new ProductAttributeValue();
                    value.setProduct(product);
                    value.setAttribute(definition);
                    product.getAttributeValues().add(value);
                }
                value.setValue(entry.getValue().trim());
                retained.add(definition.getId());
            }
        }
        product.getAttributeValues().removeIf(value -> !retained.contains(value.getAttribute().getId()));
    }

    private List<ProductVariant> applyVariants(Product product, List<VariantUpsertRequest> requests,
                                               Map<String, AttributeDefinition> definitions,
                                               Product existingProduct) {
        Set<String> skus = new HashSet<>();
        Set<String> signatures = new HashSet<>();
        List<ProductVariant> created = new ArrayList<>();
        List<Long> retainedIds = new ArrayList<>();
        String actor = actor();

        for (VariantUpsertRequest request : requests) {
            if (request.price() > request.mrp()) {
                throw ApiException.badRequest("Selling price cannot be greater than MRP for " + request.sku() + ".");
            }
            String sku = request.sku().trim().toUpperCase(Locale.ROOT);
            if (!skus.add(sku)) {
                throw ApiException.badRequest("Duplicate SKU in request: " + sku);
            }
            ProductVariant variant = null;
            if (request.id() != null) {
                variant = product.getVariants().stream()
                        .filter(v -> v.getId().equals(request.id())).findFirst()
                        .orElseThrow(() -> ApiException.badRequest("Variant " + request.id()
                                + " does not belong to this product."));
            } else {
                variant = product.getVariants().stream()
                        .filter(v -> v.getSku().equalsIgnoreCase(sku)).findFirst().orElse(null);
            }
            if (variant == null) {
                if (variantRepository.existsBySku(sku)) {
                    throw ApiException.conflict("SKU_TAKEN", "SKU " + sku + " is already used by another variant.");
                }
                variant = new ProductVariant();
                variant.setProduct(product);
                variant.setSku(sku);
                variant.setBasePrice(request.price());
                product.getVariants().add(variant);
                created.add(variant);
            } else {
                if (variantRepository.existsBySkuAndIdNot(sku, variant.getId())) {
                    throw ApiException.conflict("SKU_TAKEN", "SKU " + sku + " is already used by another variant.");
                }
                long oldPrice = variant.getPrice();
                long oldMrp = variant.getMrp();
                variant.setSku(sku);
                variant.setPrice(request.price());
                variant.setBasePrice(request.price());
                variant.setMrp(request.mrp());
                variantRepository.save(variant);
                pricingService.recordChange(variant, oldPrice, oldMrp, actor, "Product edit");
            }
            if (variant.getId() != null) {
                retainedIds.add(variant.getId());
            }
            String signature = buildOptionSignature(request.options());
            if (!signatures.add(signature)) {
                throw ApiException.badRequest("Two variants have the same option combination: " + sku);
            }
            variant.setWeightGrams(request.weightGrams());
            variant.setImageUrl(storageService.normalizeKey(request.imageUrl()));
            variant.setBarcode(request.barcode());
            if (request.active() != null) {
                variant.setActive(request.active());
            }
            variant.setMrp(request.mrp());
            variant.setPrice(request.price());
            if (variant.getId() == null) {
                variant.setBasePrice(request.price());
            }
            applyVariantOptions(variant, request.options(), definitions);
        }

        for (ProductVariant variant : product.getVariants()) {
            if (variant.getId() != null && !retainedIds.contains(variant.getId())) {
                variant.setActive(false);
            }
        }
        if (product.getVariants().isEmpty()) {
            throw ApiException.badRequest("Add at least one variant.");
        }
        return created;
    }

    private void applyVariantOptions(ProductVariant variant, Map<String, String> options,
                                     Map<String, AttributeDefinition> definitions) {
        if (options != null) {
            for (String key : options.keySet()) {
                AttributeDefinition definition = definitions.get(key);
                if (definition == null || definition.getScope() != AttributeScope.VARIANT) {
                    throw ApiException.badRequest("Unknown variant option: " + key);
                }
            }
        }
        Map<Long, VariantAttributeValue> existing = new HashMap<>();
        for (VariantAttributeValue value : variant.getOptionValues()) {
            existing.put(value.getAttribute().getId(), value);
        }
        Set<Long> retained = new HashSet<>();
        if (options != null) {
            for (Map.Entry<String, String> entry : options.entrySet()) {
                if (entry.getValue() == null || entry.getValue().isBlank()) {
                    continue;
                }
                AttributeDefinition definition = definitions.get(entry.getKey());
                VariantAttributeValue value = existing.get(definition.getId());
                if (value == null) {
                    value = new VariantAttributeValue();
                    value.setVariant(variant);
                    value.setAttribute(definition);
                    variant.getOptionValues().add(value);
                }
                value.setValue(entry.getValue().trim());
                retained.add(definition.getId());
            }
        }
        variant.getOptionValues().removeIf(value -> !retained.contains(value.getAttribute().getId()));
    }

    private void validateRequest(ProductUpsertRequest request,
                                 Map<String, AttributeDefinition> definitions, Product existing) {
        // Product attributes
        if (request.attributes() != null) {
            for (String key : request.attributes().keySet()) {
                if (!definitions.containsKey(key)
                        || definitions.get(key).getScope() != AttributeScope.PRODUCT) {
                    throw ApiException.badRequest("Unknown product attribute: " + key);
                }
            }
        }
        for (AttributeDefinition definition : definitions.values()) {
            if (definition.getScope() == AttributeScope.PRODUCT && definition.isRequired()) {
                String value = request.attributes() == null ? null : request.attributes().get(definition.getKey());
                if (value == null || value.isBlank()) {
                    throw ApiException.badRequest("Select a value for " + definition.getLabel() + ".");
                }
            }
        }
        // Variant options
        Set<String> seen = new HashSet<>();
        for (VariantUpsertRequest variant : request.variants()) {
            if (variant.price() > variant.mrp()) {
                throw ApiException.badRequest("Selling price cannot exceed MRP for " + variant.sku() + ".");
            }
            if (!seen.add(variant.sku().trim().toUpperCase(Locale.ROOT))) {
                throw ApiException.badRequest("Duplicate SKU: " + variant.sku());
            }
            if (variant.options() != null) {
                for (String key : variant.options().keySet()) {
                    AttributeDefinition definition = definitions.get(key);
                    if (definition == null
                            || definition.getScope() != AttributeScope.VARIANT) {
                        throw ApiException.badRequest("Unknown variant option: " + key);
                    }
                    validateValue(definition, variant.options().get(key));
                }
            }
            for (AttributeDefinition definition : definitions.values()) {
                if (definition.getScope() == AttributeScope.VARIANT
                        && definition.isRequired()) {
                    String value = variant.options() == null ? null : variant.options().get(definition.getKey());
                    if (value == null || value.isBlank()) {
                        throw ApiException.badRequest("Select " + definition.getLabel()
                                + " for variant " + variant.sku() + ".");
                    }
                }
            }
        }
        if (request.attributes() != null) {
            for (Map.Entry<String, String> entry : request.attributes().entrySet()) {
                validateValue(definitions.get(entry.getKey()), entry.getValue());
            }
        }
    }

    private void validateValue(AttributeDefinition definition, String value) {
        if (definition == null || value == null || value.isBlank()) {
            return;
        }
        switch (definition.getDataType()) {
            case NUMBER -> {
                try {
                    new BigDecimal(value.trim());
                } catch (NumberFormatException ex) {
                    throw ApiException.badRequest(definition.getLabel() + " must be a number.");
                }
            }
            case BOOLEAN -> {
                if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                    throw ApiException.badRequest(definition.getLabel() + " must be true or false.");
                }
            }
            case ENUM -> {
                if (!definition.getOptions().contains(value.trim())) {
                    throw ApiException.badRequest("Choose a valid " + definition.getLabel() + ".");
                }
            }
            default -> {
            }
        }
    }

    private Map<String, AttributeDefinition> definitions(Long categoryId) {
        Map<String, AttributeDefinition> map = new LinkedHashMap<>();
        attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(categoryId)
                .forEach(d -> map.put(d.getKey(), d));
        return map;
    }

    private void ensureInventoryRows(List<ProductVariant> variants) {
        List<Warehouse> warehouses = warehouseRepository.findByActiveTrueOrderByPriorityAsc();
        for (ProductVariant variant : variants) {
            for (Warehouse warehouse : warehouses) {
                inventoryRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId())
                        .orElseGet(() -> {
                            Inventory inventory = new Inventory();
                            inventory.setVariant(variant);
                            inventory.setWarehouse(warehouse);
                            inventory.setOnHand(0);
                            inventory.setReserved(0);
                            return inventoryRepository.save(inventory);
                        });
            }
        }
    }

    private String uniqueSlugOrThrow(String value, Long id) {
        String slug = SlugUtils.slugify(value);
        boolean exists = id == null ? categoryRepository.existsBySlug(slug)
                : categoryRepository.existsBySlugAndIdNot(slug, id);
        if (exists) {
            throw ApiException.conflict("SLUG_TAKEN", "That category URL is already in use.");
        }
        return slug;
    }

    private String uniqueProductSlug(String value, Long id) {
        String slug = SlugUtils.slugify(value);
        boolean exists = id == null ? productRepository.existsBySlug(slug)
                : productRepository.existsBySlugAndIdNot(slug, id);
        if (exists) {
            throw ApiException.conflict("SLUG_TAKEN", "That product URL is already in use.");
        }
        return slug;
    }

    private String buildOptionSignature(Map<String, String> options) {
        if (options == null) {
            return "";
        }
        return options.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey() + "=" + e.getValue()).reduce((a, b) -> a + "|" + b).orElse("");
    }

    private String actor() {
        var user = currentUserService.currentOrNull();
        return user == null ? "system" : user.name();
    }
}
