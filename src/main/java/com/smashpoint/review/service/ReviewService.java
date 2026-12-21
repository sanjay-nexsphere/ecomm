package com.smashpoint.review.service;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.notification.service.NotificationService;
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

public interface ReviewService {

    public ReviewPage productReviews(String slug, String sort, int page, int size);

    public ReviewSummary summary(Long productId);

    public ReviewView create(AuthUser auth, CreateReviewRequest request);

    public ReviewView update(AuthUser auth, Long reviewId, UpdateReviewRequest request);

    public void delete(AuthUser auth, Long reviewId);

    public List<ReviewView> myReviews(AuthUser auth);

    public List<ReviewableItem> reviewableItems(AuthUser auth);

    public PagedResponse<AdminReviewView> adminSearch(ReviewStatus status, Long productId, String q, int page, int size);

    public AdminReviewView approve(Long id, String actor);

    public AdminReviewView reject(Long id, RejectReviewRequest request, String actor);

    public AdminReviewView reply(Long id, ReplyRequest request, String actor);
}
