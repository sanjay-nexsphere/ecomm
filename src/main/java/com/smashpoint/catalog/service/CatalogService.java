package com.smashpoint.catalog.service;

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
import com.smashpoint.catalog.entities.Category;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.VariantAttributeValue;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.AttributeDefinitionRepository;
import com.smashpoint.catalog.repository.CategoryRepository;
import com.smashpoint.catalog.repository.PriceHistoryRepository;
import com.smashpoint.catalog.repository.ProductAttributeValueRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.VariantAttributeValueRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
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

public interface CatalogService {

    public static final String DELIVERY_NOTE = "Free delivery over ₹1,499 · Dispatched in 24–48 hours";

    public List<CategorySummary> categories();

    public CategoryDetail category(String slug);

    public CategoryDetail categoryById(Long id);

    public FiltersResponse filters(String slug);

    public PagedResponse<ProductSummary> products(ProductQuery request);

    public ProductDetail product(String slug);

    public List<ProductSummary> recommendations(String slug);

    public List<ProductDetail> compare(List<Long> ids);

    public List<ProductSummary> suggestions(String q);

    public List<ProductSummary> featured(int limit);

    public List<ProductSummary> bestSellers(int limit);

    public List<ProductSummary> newArrivals(int limit);

    public List<ProductSummary> summariesByCategory(Long categoryId, int limit);

    public CategorySummary categorySummary(Category category);

    public AttributeDefinitionDto attributeDto(AttributeDefinition definition);

    public ProductSummary summary(Product product);

    public ProductDetail detail(Product product, boolean includeInactiveVariants);

    public VariantView variantView(ProductVariant variant);
}
