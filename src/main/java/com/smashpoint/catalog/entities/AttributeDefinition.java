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
@Table(name = "attribute_definitions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_attribute_category_key", columnNames = {"category_id", "attr_key"})
})
@Getter
@Setter
@NoArgsConstructor
public class AttributeDefinition extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "attr_key", nullable = false, length = 80)
    private String key;

    @Column(nullable = false, length = 120)
    private String label;

    @Column(length = 500)
    private String helpText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttributeType dataType = AttributeType.ENUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttributeScope scope = AttributeScope.PRODUCT;

    @Column(length = 20)
    private String unit;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "attribute_options", joinColumns = @JoinColumn(name = "attribute_id"))
    @Column(name = "option_value", length = 120)
    private List<String> options = new ArrayList<>();

    private boolean filterable = true;
    private boolean comparable = true;
    private boolean required;
    private int displayOrder;

}
