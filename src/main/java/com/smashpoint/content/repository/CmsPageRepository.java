package com.smashpoint.content.repository;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.entities.CmsPage;
import com.smashpoint.content.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CmsPageRepository extends JpaRepository<CmsPage, Long> {

    Optional<CmsPage> findBySlugAndPublishedTrue(String slug);

    Optional<CmsPage> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<CmsPage> findByPublishedTrueOrderByDisplayOrderAsc();

    boolean existsBySlugAndIdNot(String slug, Long id);
}
