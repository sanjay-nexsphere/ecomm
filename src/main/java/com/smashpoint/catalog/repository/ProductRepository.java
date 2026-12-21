package com.smashpoint.catalog.repository;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySlugAndActiveTrue(String slug);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    long countByActiveTrue();

    long countByCategoryId(Long categoryId);

    long countByCategoryIdAndActiveTrue(Long categoryId);

    List<Product> findTop8ByActiveTrueAndFeaturedTrueOrderByCreatedAtDesc();

    List<Product> findTop8ByActiveTrueOrderByTotalSoldDesc();

    List<Product> findTop8ByActiveTrueOrderByCreatedAtDesc();

    List<Product> findTop4ByActiveTrueAndCategoryIdNotAndBestSellerTrueOrderByAvgRatingDesc(Long categoryId);

    List<Product> findTop4ByActiveTrueAndCategoryIdNotOrderByAvgRatingDesc(Long categoryId);

    List<Product> findTop4ByActiveTrueAndCategoryIdAndIdNotOrderByAvgRatingDesc(Long categoryId, Long id);

    @Query("select distinct p.brand from Product p where p.category.id = :categoryId and p.active = true order by p.brand")
    List<String> distinctBrands(@Param("categoryId") Long categoryId);

    @Query("select distinct p.countryOfOrigin from Product p where p.active = true and p.countryOfOrigin is not null order by p.countryOfOrigin")
    List<String> distinctOrigins();

    @Query("select distinct p.countryOfOrigin from Product p where p.category.id = :categoryId and p.active = true and p.countryOfOrigin is not null order by p.countryOfOrigin")
    List<String> distinctOriginsForCategory(@Param("categoryId") Long categoryId);

    @Query("select coalesce(min(p.minPrice), 0), coalesce(max(p.maxPrice), 0) from Product p " +
            "where p.active = true and (:categoryId is null or p.category.id = :categoryId)")
    Object[] priceRange(@Param("categoryId") Long categoryId);

    @Query("select p from Product p where (:q is null or lower(p.name) like lower(concat('%', :q, '%')) " +
            "or lower(p.brand) like lower(concat('%', :q, '%'))) " +
            "and (:categoryId is null or p.category.id = :categoryId) " +
            "and (:active is null or p.active = :active) order by p.updatedAt desc")
    Page<Product> adminSearch(@Param("q") String q, @Param("categoryId") Long categoryId,
                              @Param("active") Boolean active, Pageable pageable);

    @Query("select p from Product p where p.active = true and lower(p.name) like lower(concat('%', :q, '%')) " +
            "order by p.totalSold desc")
    List<Product> quickSearch(@Param("q") String q, Pageable pageable);
}
