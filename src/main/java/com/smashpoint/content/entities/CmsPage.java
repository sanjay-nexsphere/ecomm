package com.smashpoint.content.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cms_pages", indexes = @Index(name = "idx_page_slug", columnList = "slug"))
@Getter
@Setter
@NoArgsConstructor
public class CmsPage extends BaseEntity {

    @Column(nullable = false, unique = true, length = 140)
    private String slug;

    @Column(nullable = false, length = 180)
    private String title;

    /** MySQL TEXT holds up to 16,383 utf8mb4 characters. */
    @Column(columnDefinition = "text", nullable = false, length = 16000)
    private String content;

    @Column(length = 200)
    private String seoTitle;

    @Column(length = 500)
    private String seoDescription;

    private boolean published = true;
    private boolean showInFooter = true;
    private int displayOrder;
    private String effectiveDate;
}
