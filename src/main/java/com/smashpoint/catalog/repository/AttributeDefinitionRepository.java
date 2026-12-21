package com.smashpoint.catalog.repository;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.AttributeDefinition;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttributeDefinitionRepository extends JpaRepository<AttributeDefinition, Long> {

    List<AttributeDefinition> findByCategoryIdOrderByDisplayOrderAscIdAsc(Long categoryId);

    Optional<AttributeDefinition> findByCategoryIdAndKey(Long categoryId, String key);

    boolean existsByCategoryIdAndKey(Long categoryId, String key);

    boolean existsByCategoryIdAndKeyAndIdNot(Long categoryId, String key, Long id);

    long countByCategoryId(Long categoryId);
}
