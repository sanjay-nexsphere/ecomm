package com.smashpoint.review.repository;

import com.smashpoint.review.beans.*;
import com.smashpoint.review.controller.*;
import com.smashpoint.review.entities.*;
import com.smashpoint.review.entities.Review;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByIdAndUserId(Long id, Long userId);

    Optional<Review> findByOrderItemId(Long orderItemId);

    boolean existsByOrderItemId(Long orderItemId);

    Page<Review> findByProductIdAndStatus(Long productId, ReviewStatus status, Pageable pageable);

    List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByStatus(ReviewStatus status);

    @Query("select coalesce(avg(r.rating), 0), count(r) from Review r " +
            "where r.product.id = :productId and r.status = 'APPROVED'")
    Object[] ratingStats(@Param("productId") Long productId);

    @Query("select r.rating, count(r) from Review r where r.product.id = :productId " +
            "and r.status = 'APPROVED' group by r.rating")
    List<Object[]> ratingHistogram(@Param("productId") Long productId);

    @Query("select count(r) from Review r where r.product.id = :productId " +
            "and r.status = 'APPROVED' and r.images is not empty")
    long countWithImages(@Param("productId") Long productId);

    @Query("select r from Review r where (:status is null or r.status = :status) " +
            "and (:productId is null or r.product.id = :productId) " +
            "and (:q is null or lower(r.comment) like lower(concat('%', :q, '%')) " +
            "or lower(r.title) like lower(concat('%', :q, '%')) " +
            "or lower(r.user.email) like lower(concat('%', :q, '%')) " +
            "or lower(r.product.name) like lower(concat('%', :q, '%'))) " +
            "order by r.createdAt desc")
    Page<Review> adminSearch(@Param("status") ReviewStatus status, @Param("productId") Long productId,
                             @Param("q") String q, Pageable pageable);
}
