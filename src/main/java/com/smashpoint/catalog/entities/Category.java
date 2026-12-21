package com.smashpoint.catalog.entities;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories", indexes = @Index(name = "idx_category_slug", columnList = "slug"))
@Getter
@Setter
@NoArgsConstructor
public class Category extends BaseEntity {

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String tagline;

    @Column(columnDefinition = "text", length = 4000)
    private String description;

    @Column(length = 500)
    private String imageUrl;

    @Column(length = 40)
    private String accentColor = "#C8F135";

    @Column(nullable = false)
    private int taxRate = 12;

    @Column(length = 20)
    private String hsnCode;

    private int returnWindowDays = 7;
    private int warrantyMonths;

    @Column(columnDefinition = "text", length = 4000)
    private String returnPolicy;

    @Column(columnDefinition = "text", length = 8000)
    private String sizeChart;

    @Column(length = 200)
    private String metaTitle;

    @Column(length = 500)
    private String metaDescription;

    private boolean active = true;
    private int displayOrder;

    @OneToMany(mappedBy = "category", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, id ASC")
    private List<AttributeDefinition> attributes = new ArrayList<>();

    public int effectiveTaxRate() {
        return taxRate;
    }
}
