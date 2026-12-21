package com.smashpoint.review.service.impl;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.common.StorageService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.repository.OrderItemRepository;
import com.smashpoint.review.beans.*;
import com.smashpoint.review.beans.AdminReviewView;
import com.smashpoint.review.beans.CreateReviewRequest;
import com.smashpoint.review.beans.RatingBucket;
import com.smashpoint.review.beans.RejectReviewRequest;
import com.smashpoint.review.beans.ReplyRequest;
import com.smashpoint.review.beans.ReviewableItem;
import com.smashpoint.review.beans.ReviewPage;
import com.smashpoint.review.beans.ReviewSummary;
import com.smashpoint.review.beans.ReviewView;
import com.smashpoint.review.beans.UpdateReviewRequest;
import com.smashpoint.review.controller.*;
import com.smashpoint.review.entities.*;
import com.smashpoint.review.entities.Review;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.repository.*;
import com.smashpoint.review.repository.ReviewRepository;
import com.smashpoint.review.service.*;
import com.smashpoint.review.service.ReviewService;
import com.smashpoint.security.AuthUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final StorageService storageService;

    // ------------------------------------------------------------------ public

    @Transactional(readOnly = true)
    public ReviewPage productReviews(String slug, String sort, int page, int size) {
        Product product = productRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Product not found."));
        Sort sorting = switch (sort == null ? "newest" : sort) {
            case "helpful" -> Sort.by(Sort.Direction.DESC, "helpfulCount")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "highest" -> Sort.by(Sort.Direction.DESC, "rating")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "lowest" -> Sort.by(Sort.Direction.ASC, "rating")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Page<Review> result = reviewRepository.findByProductIdAndStatus(product.getId(),
                ReviewStatus.APPROVED, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                        sorting));
        return new ReviewPage(summary(product.getId()),
                result.getContent().stream().map(this::view).toList(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ReviewSummary summary(Long productId) {
        Object[] stats = reviewRepository.ratingStats(productId);
        if (stats != null && stats.length == 1 && stats[0] instanceof Object[] nested) {
            stats = nested;
        }
        double average = stats == null || stats[0] == null ? 0 : ((Number) stats[0]).doubleValue();
        long total = stats == null || stats[1] == null ? 0 : ((Number) stats[1]).longValue();
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (int stars = 5; stars >= 1; stars--) {
            counts.put(stars, 0L);
        }
        for (Object[] row : reviewRepository.ratingHistogram(productId)) {
            counts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        List<RatingBucket> distribution = new ArrayList<>();
        counts.forEach((stars, count) -> distribution.add(new RatingBucket(stars, count)));
        return new ReviewSummary(round(average), total,
                reviewRepository.countWithImages(productId), distribution);
    }

    // ------------------------------------------------------------------ customer

    @Transactional
    public ReviewView create(AuthUser auth, CreateReviewRequest request) {
        Long userId = requireCustomer(auth);
        User user = userRepository.findActiveById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Your account is no longer available."));
        OrderItem item = orderItemRepository.findById(request.orderItemId())
                .orElseThrow(() -> ApiException.notFound("Order item not found."));
        if (item.getOrder().getUser() == null || !item.getOrder().getUser().getId().equals(userId)) {
            throw ApiException.forbidden("You can only review items you purchased.");
        }
        if (item.getOrder().getDeliveredAt() == null) {
            throw ApiException.conflict("REVIEW_NOT_OPEN",
                    "You can review this item after it is delivered.");
        }
        if (item.activeQuantity() <= 0) {
            throw ApiException.conflict("REVIEW_NOT_OPEN",
                    "This item was cancelled or returned, so it cannot be reviewed.");
        }
        if (reviewRepository.existsByOrderItemId(item.getId())) {
            throw ApiException.conflict("REVIEW_EXISTS", "You have already reviewed this item.");
        }
        Review review = new Review();
        review.setProduct(item.getProduct());
        review.setUser(user);
        review.setOrderItem(item);
        review.setOrderNumber(item.getOrder().getOrderNumber());
        review.setRating(request.rating());
        review.setTitle(clean(request.title()));
        review.setComment(request.comment().trim());
        review.setImages(cleanImages(request.images()));
        review.setStatus(ReviewStatus.PENDING);
        review.setVerifiedPurchase(true);
        reviewRepository.save(review);
        return view(review);
    }

    @Transactional
    public ReviewView update(AuthUser auth, Long reviewId,
                                        UpdateReviewRequest request) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, requireCustomer(auth))
                .orElseThrow(() -> ApiException.notFound("Review not found."));
        review.setRating(request.rating());
        review.setTitle(clean(request.title()));
        review.setComment(request.comment().trim());
        review.setImages(cleanImages(request.images()));
        review.setStatus(ReviewStatus.PENDING);
        review.setRejectionReason(null);
        review.setModeratedBy(null);
        review.setModeratedAt(null);
        reviewRepository.save(review);
        recalculate(review.getProduct().getId());
        return view(review);
    }

    @Transactional
    public void delete(AuthUser auth, Long reviewId) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, requireCustomer(auth))
                .orElseThrow(() -> ApiException.notFound("Review not found."));
        Long productId = review.getProduct().getId();
        reviewRepository.delete(review);
        recalculate(productId);
    }

    @Transactional(readOnly = true)
    public List<ReviewView> myReviews(AuthUser auth) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(requireCustomer(auth)).stream()
                .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<ReviewableItem> reviewableItems(AuthUser auth) {
        return orderItemRepository.findReviewableItems(requireCustomer(auth)).stream()
                .map(item -> new ReviewableItem(item.getId(),
                        item.getOrder().getOrderNumber(), item.getProduct().getId(),
                        item.getProduct().getSlug(), item.getProductName(), storageService.url(item.getImageUrl()),
                        item.getSku(), item.getOptionSummary(), item.getOrder().getDeliveredAt(),
                        reviewRepository.existsByOrderItemId(item.getId())))
                .toList();
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PagedResponse<AdminReviewView> adminSearch(ReviewStatus status, Long productId,
                                                                 String q, int page, int size) {
        return PagedResponse.of(reviewRepository.adminSearch(status, productId,
                blankToNull(q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))),
                this::adminView);
    }

    @Transactional
    public AdminReviewView approve(Long id, String actor) {
        Review review = require(id);
        review.setStatus(ReviewStatus.APPROVED);
        review.setRejectionReason(null);
        review.setModeratedBy(actor);
        review.setModeratedAt(Instant.now());
        reviewRepository.save(review);
        recalculate(review.getProduct().getId());
        notifyUser(review, NotificationTypes.REVIEW_APPROVED,
                NotificationVariables.of("customerName", review.getUser().getName(),
                        "productName", review.getProduct().getName(),
                        "rating", review.getRating(),
                        "slug", review.getProduct().getSlug()));
        return adminView(review);
    }

    @Transactional
    public AdminReviewView reject(Long id, RejectReviewRequest request,
                                             String actor) {
        Review review = require(id);
        review.setStatus(ReviewStatus.REJECTED);
        review.setRejectionReason(request.reason());
        review.setModeratedBy(actor);
        review.setModeratedAt(Instant.now());
        reviewRepository.save(review);
        recalculate(review.getProduct().getId());
        notifyUser(review, NotificationTypes.REVIEW_REJECTED,
                NotificationVariables.of("customerName", review.getUser().getName(),
                        "productName", review.getProduct().getName(),
                        "reason", request.reason()));
        return adminView(review);
    }

    @Transactional
    public AdminReviewView reply(Long id, ReplyRequest request, String actor) {
        Review review = require(id);
        review.setAdminReply(request.message().trim());
        review.setRepliedAt(Instant.now());
        review.setModeratedBy(actor);
        review.setModeratedAt(review.getModeratedAt() == null ? Instant.now() : review.getModeratedAt());
        reviewRepository.save(review);
        notifyUser(review, NotificationTypes.REVIEW_REPLIED,
                NotificationVariables.of("customerName", review.getUser().getName(),
                        "productName", review.getProduct().getName(),
                        "replyMessage", request.message(),
                        "slug", review.getProduct().getSlug()));
        return adminView(review);
    }

    // ------------------------------------------------------------------ helpers

    private void recalculate(Long productId) {
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return;
        }
        Object[] stats = reviewRepository.ratingStats(productId);
        if (stats != null && stats.length == 1 && stats[0] instanceof Object[] nested) {
            stats = nested;
        }
        double average = stats == null || stats[0] == null ? 0 : ((Number) stats[0]).doubleValue();
        long count = stats == null || stats[1] == null ? 0 : ((Number) stats[1]).longValue();
        product.setAvgRating(round(average));
        product.setReviewCount((int) count);
        productRepository.save(product);
    }

    private Review require(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Review not found."));
    }

    private Long requireCustomer(AuthUser auth) {
        if (auth == null || auth.id() == null || auth.isGuest()) {
            throw ApiException.unauthorized("Please sign in to review your purchases.");
        }
        return auth.id();
    }

    private BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private List<String> cleanImages(List<String> images) {
        if (images == null) {
            return new ArrayList<>();
        }
        return images.stream().filter(s -> s != null && !s.isBlank()).limit(6)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String reviewerName(User user) {
        String name = user.getName() == null ? "SmashPoint customer" : user.getName().trim();
        String[] parts = name.split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }

    private ReviewView view(Review review) {
        return new ReviewView(review.getId(), review.getProduct().getId(),
                review.getProduct().getSlug(), review.getProduct().getName(),
                storageService.url(review.getProduct().getPrimaryImageUrl()), review.getRating(), review.getTitle(),
                review.getComment(), List.copyOf(review.getImages()), review.getStatus().name(),
                review.isVerifiedPurchase(), review.getHelpfulCount(),
                reviewerName(review.getUser()), review.getAdminReply(), review.getRepliedAt(),
                review.getRejectionReason(), review.getOrderNumber(), review.getCreatedAt(),
                review.getUpdatedAt());
    }

    private AdminReviewView adminView(Review review) {
        return new AdminReviewView(review.getId(), review.getProduct().getId(),
                review.getProduct().getSlug(), review.getProduct().getName(), review.getRating(),
                review.getTitle(), review.getComment(), List.copyOf(review.getImages()),
                review.getStatus().name(), review.isVerifiedPurchase(), review.getHelpfulCount(),
                review.getUser().getName(), review.getUser().getEmail(), review.getOrderNumber(),
                review.getAdminReply(), review.getRepliedAt(), review.getModeratedBy(),
                review.getModeratedAt(), review.getRejectionReason(), review.getCreatedAt(),
                review.getUpdatedAt());
    }

    private void notifyUser(Review review, String type, Map<String, Object> variables) {
        try {
            if (review.getUser().getEmail() != null) {
                notificationService.sendEmail(type, review.getUser().getEmail(), variables, "REVIEW",
                        String.valueOf(review.getId()));
            }
        } catch (Exception ex) {
            log.warn("Could not send review notification: {}", ex.getMessage());
        }
    }
}
