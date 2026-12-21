package com.smashpoint.review.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.review.beans.*;
import com.smashpoint.review.controller.*;
import com.smashpoint.review.repository.*;
import com.smashpoint.review.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reviews", indexes = {
        @Index(name = "idx_review_product", columnList = "product_id"),
        @Index(name = "idx_review_user", columnList = "user_id"),
        @Index(name = "idx_review_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_review_order_item", columnNames = "order_item_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Review extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @Column(nullable = false)
    private int rating;

    @Column(length = 120)
    private String title;

    @Column(columnDefinition = "text", nullable = false, length = 4000)
    private String comment;

    @ElementCollection
    @CollectionTable(name = "review_images", joinColumns = @JoinColumn(name = "review_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 1000)
    private List<String> images = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewStatus status = ReviewStatus.PENDING;

    @Column(nullable = false)
    private boolean verifiedPurchase = true;

    @Column(length = 40)
    private String orderNumber;

    @Column(nullable = false)
    private long helpfulCount;

    @Column(columnDefinition = "text", length = 2000)
    private String adminReply;

    private Instant repliedAt;

    @Column(length = 80)
    private String moderatedBy;

    private Instant moderatedAt;

    @Column(length = 500)
    private String rejectionReason;
}
