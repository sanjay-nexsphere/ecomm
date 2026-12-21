package com.smashpoint.catalog.service.impl;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.beans.AttributeDefinitionDto;
import com.smashpoint.catalog.beans.AttributeSpec;
import com.smashpoint.catalog.beans.CategoryDetail;
import com.smashpoint.catalog.beans.CategoryRef;
import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.FilterFacet;
import com.smashpoint.catalog.beans.FilterOption;
import com.smashpoint.catalog.beans.FiltersResponse;
import com.smashpoint.catalog.beans.PriceRange;
import com.smashpoint.catalog.beans.ProductDetail;
import com.smashpoint.catalog.beans.ProductQuery;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.catalog.beans.VariantView;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.AttributeDefinition;
import com.smashpoint.catalog.entities.AttributeScope;
import com.smashpoint.catalog.entities.AttributeType;
import com.smashpoint.catalog.entities.Category;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.VariantAttributeValue;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.AttributeDefinitionRepository;
import com.smashpoint.catalog.repository.AttributeFacet;
import com.smashpoint.catalog.repository.CategoryRepository;
import com.smashpoint.catalog.repository.Facet;
import com.smashpoint.catalog.repository.PriceHistoryRepository;
import com.smashpoint.catalog.repository.ProductAttributeValueRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.VariantAttributeValueRepository;
import com.smashpoint.catalog.service.*;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.common.StorageService;
import jakarta.persistence.criteria.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final CategoryRepository categoryRepository;
    private final AttributeDefinitionRepository attributeRepository;
    private final ProductRepository productRepository;
    private final ProductAttributeValueRepository productAttributeValueRepository;
    private final VariantAttributeValueRepository variantAttributeValueRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final StorageService storageService;

    public static final String DELIVERY_NOTE = "Free delivery over ₹1,499 · Dispatched in 24–48 hours";

    @Transactional(readOnly = true)
    public List<CategorySummary> categories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .map(this::categorySummary).toList();
    }

    @Transactional(readOnly = true)
    public CategoryDetail category(String slug) {
        Category category = categoryRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        return categoryDetail(category);
    }

    @Transactional(readOnly = true)
    public CategoryDetail categoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        return categoryDetail(category);
    }

    private CategoryDetail categoryDetail(Category category) {
        List<AttributeDefinitionDto> attributes =
                attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(category.getId())
                        .stream().map(this::attributeDto).toList();
        return new CategoryDetail(categorySummary(category), attributes,
                category.getSizeChart(), category.getReturnPolicy());
    }

    @Transactional(readOnly = true)
    public FiltersResponse filters(String slug) {
        Category category = categoryRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Category not found."));
        List<AttributeDefinition> definitions =
                attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(category.getId());

        Map<String, Map<String, Long>> facetValues = new HashMap<>();
        for (AttributeFacet facet
                : productAttributeValueRepository.facets(category.getId())) {
            facetValues.computeIfAbsent(facet.getAttributeKey(), k -> new LinkedHashMap<>())
                    .merge(facet.getValue(), facet.getCount() == null ? 0 : facet.getCount(), Long::sum);
        }
        for (Facet facet
                : variantAttributeValueRepository.facets(category.getId())) {
            facetValues.computeIfAbsent(facet.getAttributeKey(), k -> new LinkedHashMap<>())
                    .merge(facet.getValue(), facet.getCount() == null ? 0 : facet.getCount(), Long::sum);
        }

        List<FilterFacet> filters = new ArrayList<>();
        for (AttributeDefinition definition : definitions) {
            if (!definition.isFilterable() || definition.getDataType() == AttributeType.TEXT) {
                continue;
            }
            Map<String, Long> values = facetValues.get(definition.getKey());
            if (values == null || values.isEmpty()) {
                continue;
            }
            List<FilterOption> options = values.entrySet().stream()
                    .map(e -> new FilterOption(e.getKey(), e.getValue()))
                    .sorted(optionComparator(definition))
                    .toList();
            filters.add(new FilterFacet(definition.getKey(), definition.getLabel(),
                    definition.getScope().name(), definition.getDataType().name(),
                    definition.getUnit(), options));
        }

        Object[] range = productRepository.priceRange(category.getId());
        long min = range != null && range.length > 0 ? ((Number) range[0]).longValue() : 0;
        long max = range != null && range.length > 1 ? ((Number) range[1]).longValue() : 0;

        return new FiltersResponse(category.getId(), category.getSlug(), category.getName(),
                filters, productRepository.distinctBrands(category.getId()),
                productRepository.distinctOriginsForCategory(category.getId()).stream()
                        .map(origin -> new FilterOption(origin, 0))
                        .toList(),
                new PriceRange(min, max),
                categoryRepository.countActiveProducts(category.getId()));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductSummary> products(ProductQuery request) {
        Category category = null;
        if (request.category() != null && !request.category().isBlank()) {
            category = categoryRepository.findBySlugAndActiveTrue(request.category())
                    .orElseThrow(() -> ApiException.notFound("Category not found."));
        }
        Map<String, AttributeDefinition> definitions = new HashMap<>();
        if (category != null) {
            attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(category.getId())
                    .forEach(a -> definitions.put(a.getKey(), a));
        }
        if (request.attributes() != null && !request.attributes().isEmpty() && category == null) {
            throw ApiException.badRequest("Choose a category before applying attribute filters.");
        }
        Category finalCategory = category;
        Specification<Product> specification = buildSpecification(request, finalCategory, definitions);
        int size = Math.min(Math.max(request.size(), 1), 48);
        int page = Math.max(request.page(), 0);
        Pageable pageable = PageRequest.of(page, size, resolveSort(request.sort()));
        Page<Product> result = productRepository.findAll(specification, pageable);
        return PagedResponse.of(result, this::summary);
    }

    @Transactional(readOnly = true)
    public ProductDetail product(String slug) {
        Product product = productRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        return detail(product, false);
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> recommendations(String slug) {
        Product product = productRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        List<Product> related = productRepository.findTop4ByActiveTrueAndCategoryIdAndIdNotOrderByAvgRatingDesc(
                product.getCategory().getId(), product.getId());
        if (related.size() < 4) {
            List<Product> crossSell = productRepository
                    .findTop4ByActiveTrueAndCategoryIdNotAndBestSellerTrueOrderByAvgRatingDesc(
                            product.getCategory().getId());
            LinkedHashMap<Long, Product> merged = new LinkedHashMap<>();
            related.forEach(p -> merged.put(p.getId(), p));
            crossSell.forEach(p -> merged.putIfAbsent(p.getId(), p));
            related = merged.values().stream().limit(4).toList();
        }
        return related.stream().map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductDetail> compare(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Long> limited = ids.stream().distinct().limit(4).toList();
        List<ProductDetail> result = new ArrayList<>();
        for (Long id : limited) {
            productRepository.findById(id)
                    .filter(Product::isActive)
                    .ifPresent(product -> result.add(detail(product, false)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> suggestions(String q) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        return productRepository.quickSearch(q.trim(), PageRequest.of(0, 6)).stream().map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> featured(int limit) {
        List<Product> products = productRepository.findTop8ByActiveTrueAndFeaturedTrueOrderByCreatedAtDesc();
        if (products.isEmpty()) {
            products = productRepository.findTop8ByActiveTrueOrderByCreatedAtDesc();
        }
        return products.stream().limit(limit).map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> bestSellers(int limit) {
        return productRepository.findTop8ByActiveTrueOrderByTotalSoldDesc().stream()
                .limit(limit).map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> newArrivals(int limit) {
        return productRepository.findTop8ByActiveTrueOrderByCreatedAtDesc().stream()
                .limit(limit).map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductSummary> summariesByCategory(Long categoryId, int limit) {
        ProductQuery query = new ProductQuery(null, null, List.of(), List.of(),
                null, null, Map.of(), "popular", false, 0, limit, false);
        Category category = categoryRepository.findById(categoryId).orElse(null);
        if (category == null) {
            return List.of();
        }
        Map<String, AttributeDefinition> defs = new HashMap<>();
        attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(categoryId)
                .forEach(a -> defs.put(a.getKey(), a));
        Page<Product> products = productRepository.findAll(buildSpecification(query, category, defs),
                PageRequest.of(0, limit, resolveSort("popular")));
        return products.getContent().stream().map(this::summary).toList();
    }

    public CategorySummary categorySummary(Category category) {
        return new CategorySummary(category.getId(), category.getSlug(), category.getName(),
                category.getTagline(), category.getDescription(), category.getImageUrl(),
                category.getAccentColor(), categoryRepository.countActiveProducts(category.getId()),
                category.getTaxRate(), category.getHsnCode(), category.getReturnWindowDays(),
                category.getWarrantyMonths(), category.getDisplayOrder(), category.isActive(),
                category.getMetaTitle(), category.getMetaDescription());
    }

    public AttributeDefinitionDto attributeDto(AttributeDefinition definition) {
        return new AttributeDefinitionDto(definition.getId(), definition.getKey(),
                definition.getLabel(), definition.getHelpText(), definition.getDataType().name(),
                definition.getScope().name(), definition.getUnit(), List.copyOf(definition.getOptions()),
                definition.isFilterable(), definition.isComparable(), definition.isRequired(),
                definition.getDisplayOrder());
    }

    public ProductSummary summary(Product product) {
        List<ProductVariant> activeVariants = product.getVariants().stream()
                .filter(ProductVariant::isActive).toList();
        ProductVariant defaultVariant = activeVariants.stream()
                .filter(v -> v.getAvailableStock() > 0)
                .min(Comparator.comparingLong(ProductVariant::getPrice))
                .orElseGet(() -> activeVariants.stream()
                        .min(Comparator.comparingLong(ProductVariant::getPrice)).orElse(null));
        long minPrice = activeVariants.stream().mapToLong(ProductVariant::getPrice).min().orElse(0);
        long maxPrice = activeVariants.stream().mapToLong(ProductVariant::getPrice).max().orElse(0);
        int totalStock = activeVariants.stream().mapToInt(v -> Math.max(v.getAvailableStock(), 0)).sum();
        Map<String, String> defaultOptions = new LinkedHashMap<>();
        if (defaultVariant != null) {
            defaultVariant.getOptionValues().forEach(ov -> defaultOptions.put(ov.getAttribute().getKey(), ov.getValue()));
        }
        return new ProductSummary(product.getId(), product.getSlug(), product.getName(),
                product.getBrand(), product.getCategory().getSlug(), product.getCategory().getName(),
                product.getCategory().getAccentColor(), storageService.url(product.getPrimaryImageUrl()),
                minPrice, maxPrice, defaultVariant == null ? 0 : defaultVariant.getMrp(),
                defaultVariant == null ? 0 : defaultVariant.discountPercent(),
                product.getAvgRating(), product.getReviewCount(), totalStock, totalStock > 0,
                product.isFeatured(), product.isBestSeller(), product.isActive(),
                product.getCountryOfOrigin(), defaultVariant == null ? null : defaultVariant.getId(),
                defaultOptions, activeVariants.size(), product.getUpdatedAt());
    }

    public ProductDetail detail(Product product, boolean includeInactiveVariants) {
        Category category = product.getCategory();
        List<AttributeDefinition> definitions =
                attributeRepository.findByCategoryIdOrderByDisplayOrderAscIdAsc(category.getId());
        Map<String, AttributeDefinition> definitionMap = new HashMap<>();
        definitions.forEach(d -> definitionMap.put(d.getKey(), d));

        Map<String, String> attributeValues = new LinkedHashMap<>();
        for (ProductAttributeValue value : product.getAttributeValues()) {
            attributeValues.put(value.getAttribute().getKey(), value.getValue());
        }
        List<AttributeSpec> specifications = new ArrayList<>();
        for (AttributeDefinition definition : definitions) {
            if (definition.getScope() != AttributeScope.PRODUCT) {
                continue;
            }
            String value = attributeValues.get(definition.getKey());
            if (value != null && !value.isBlank()) {
                specifications.add(new AttributeSpec(definition.getKey(), definition.getLabel(),
                        value, definition.getScope().name(), definition.getUnit()));
            }
        }

        List<ProductVariant> variants = product.getVariants().stream()
                .filter(v -> includeInactiveVariants || v.isActive())
                .sorted(Comparator.comparingLong(ProductVariant::getPrice))
                .toList();
        List<VariantView> variantViews = variants.stream().map(this::variantView).toList();
        List<VariantView> activeViews = variantViews.stream()
                .filter(VariantView::active).toList();
        long minPrice = activeViews.stream().mapToLong(VariantView::price).min().orElse(0);
        long maxPrice = activeViews.stream().mapToLong(VariantView::price).max().orElse(0);
        VariantView defaultVariant = activeViews.stream()
                .filter(VariantView::inStock)
                .min(Comparator.comparingLong(VariantView::price))
                .orElseGet(() -> activeViews.stream()
                        .min(Comparator.comparingLong(VariantView::price)).orElse(null));
        int totalStock = activeViews.stream().mapToInt(v -> Math.max(v.availableStock(), 0)).sum();

        return new ProductDetail(product.getId(), product.getSlug(), product.getName(),
                product.getBrand(), product.getDescription(), List.copyOf(product.getHighlights()),
                product.getImages().stream().map(storageService::url).toList(),
                product.getVideos().stream().map(storageService::url).toList(),
                storageService.url(product.getPrimaryImageUrl()),
                new CategoryRef(category.getId(), category.getSlug(), category.getName(),
                        category.getAccentColor()),
                definitions.stream().map(this::attributeDto).toList(), specifications, variantViews,
                minPrice, maxPrice, defaultVariant == null ? 0 : defaultVariant.mrp(),
                defaultVariant == null ? 0 : defaultVariant.discountPercent(),
                product.getAvgRating(), product.getReviewCount(), totalStock,
                product.getCountryOfOrigin(), effectiveHsn(product), product.effectiveTaxRate(),
                product.effectiveReturnWindow(), product.effectiveWarrantyMonths(),
                category.getReturnPolicy(), category.getSizeChart(),
                product.getNetQuantity(), product.getPackagedBy(), product.getMarketedBy(),
                product.getConsumerCare(), product.getBisNote(), product.isBisCertified(),
                product.isActive(), product.isFeatured(), product.isBestSeller(),
                product.getMetaTitle(), product.getMetaDescription(), DELIVERY_NOTE,
                product.getSellerId(), product.getCreatedAt(), product.getUpdatedAt());
    }

    public VariantView variantView(ProductVariant variant) {
        Map<String, String> options = new LinkedHashMap<>();
        variant.getOptionValues().forEach(ov -> options.put(ov.getAttribute().getKey(), ov.getValue()));
        Long minHistory = priceHistoryRepository.lowestSince(variant.getId(),
                Instant.now().minus(30, ChronoUnit.DAYS));
        long current = variant.getPrice();
        long lowest = minHistory == null ? current : Math.min(current, minHistory);
        boolean lowestIsCurrent = lowest >= current;
        int stock = Math.max(variant.getAvailableStock(), 0);
        return new VariantView(variant.getId(), variant.getSku(), options, variant.getMrp(),
                current, variant.getBasePrice(), variant.discountPercent(), lowest, lowestIsCurrent,
                stock, stock > 0, variant.isActive(), storageService.url(variant.getImageUrl()),
                variant.getWeightGrams(), variant.getBarcode());
    }

    private String effectiveHsn(Product product) {
        return product.getHsnCode() != null ? product.getHsnCode() : product.getCategory().getHsnCode();
    }

    private Comparator<FilterOption> optionComparator(AttributeDefinition definition) {
        List<String> configured = definition.getOptions();
        return Comparator.comparingInt(option -> {
            int index = configured.indexOf(option.value());
            return index < 0 ? Integer.MAX_VALUE : index;
        });
    }

    private Sort resolveSort(String sort) {
        if (sort == null) {
            sort = "";
        }
        return switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "minPrice");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "minPrice");
            case "rating" -> Sort.by(Sort.Direction.DESC, "avgRating")
                    .and(Sort.by(Sort.Direction.DESC, "reviewCount"));
            case "popular" -> Sort.by(Sort.Direction.DESC, "totalSold");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "featured").and(Sort.by(Sort.Direction.DESC, "createdAt"));
        };
    }

    private Specification<Product> buildSpecification(ProductQuery request, Category category,
                                                     Map<String, AttributeDefinition> definitions) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!request.includeInactive()) {
                predicates.add(cb.isTrue(root.get("active")));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category").get("id"), category.getId()));
            }
            if (request.q() != null && !request.q().isBlank()) {
                String term = "%" + request.q().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), term),
                        cb.like(cb.lower(root.get("brand")), term),
                        cb.like(cb.lower(cb.coalesce(root.get("description"), "")), term)));
            }
            if (request.brands() != null && !request.brands().isEmpty()) {
                predicates.add(root.get("brand").in(request.brands()));
            }
            if (request.origins() != null && !request.origins().isEmpty()) {
                predicates.add(root.get("countryOfOrigin").in(request.origins()));
            }
            if (request.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("minPrice"), request.minPrice()));
            }
            if (request.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("minPrice"), request.maxPrice()));
            }
            if (request.inStockOnly()) {
                predicates.add(cb.greaterThan(root.<Integer>get("totalStock"), 0));
            }
            if (request.attributes() != null) {
                for (Map.Entry<String, List<String>> filter : request.attributes().entrySet()) {
                    AttributeDefinition definition = definitions.get(filter.getKey());
                    if (definition == null || filter.getValue() == null || filter.getValue().isEmpty()) {
                        continue;
                    }
                    if (definition.getScope() == AttributeScope.PRODUCT) {
                        Subquery<Long> subquery = query.subquery(Long.class);
                        Root<ProductAttributeValue> valueRoot = subquery.from(ProductAttributeValue.class);
                        Join<ProductAttributeValue, AttributeDefinition> attributeJoin =
                                valueRoot.join("attribute");
                        subquery.select(valueRoot.get("product").get("id"));
                        subquery.where(cb.equal(attributeJoin.get("key"), filter.getKey()),
                                valueRoot.get("value").in(filter.getValue()));
                        predicates.add(root.get("id").in(subquery));
                    } else {
                        Subquery<Long> subquery = query.subquery(Long.class);
                        Root<VariantAttributeValue> valueRoot = subquery.from(VariantAttributeValue.class);
                        Join<VariantAttributeValue, AttributeDefinition> attributeJoin =
                                valueRoot.join("attribute");
                        Join<VariantAttributeValue, ProductVariant> variantJoin = valueRoot.join("variant");
                        subquery.select(variantJoin.get("product").get("id"));
                        subquery.where(cb.equal(attributeJoin.get("key"), filter.getKey()),
                                valueRoot.get("value").in(filter.getValue()),
                                cb.isTrue(variantJoin.get("active")));
                        predicates.add(root.get("id").in(subquery));
                    }
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
