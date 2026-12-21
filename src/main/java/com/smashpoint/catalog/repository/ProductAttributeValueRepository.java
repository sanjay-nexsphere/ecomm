package com.smashpoint.catalog.repository;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.service.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductAttributeValueRepository extends JpaRepository<ProductAttributeValue, Long> {

    @Query("select a.key as attributeKey, av.value as value, count(distinct p.id) as count " +
            "from ProductAttributeValue av join av.product p join av.attribute a " +
            "where p.category.id = :categoryId and p.active = true and a.filterable = true " +
            "group by a.key, a.displayOrder, av.value order by a.displayOrder, av.value")
    List<AttributeFacet> facets(@Param("categoryId") Long categoryId);

    long countByAttributeId(Long attributeId);

}
