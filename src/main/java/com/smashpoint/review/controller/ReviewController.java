package com.smashpoint.review.controller;

import com.smashpoint.review.beans.*;
import com.smashpoint.review.beans.CreateReviewRequest;
import com.smashpoint.review.beans.ReviewableItem;
import com.smashpoint.review.beans.ReviewView;
import com.smashpoint.review.beans.UpdateReviewRequest;
import com.smashpoint.review.entities.*;
import com.smashpoint.review.repository.*;
import com.smashpoint.review.service.*;
import com.smashpoint.review.service.ReviewService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUserService;

    @PostMapping
    public ResponseEntity<ReviewView> create(@Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.create(currentUserService.requireCustomer(), request));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ReviewView>> mine() {
        return ResponseEntity.ok(reviewService.myReviews(currentUserService.requireCustomer()));
    }

    @GetMapping("/reviewable")
    public ResponseEntity<List<ReviewableItem>> reviewable() {
        return ResponseEntity.ok(reviewService.reviewableItems(currentUserService.requireCustomer()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReviewView> update(@PathVariable Long id,
                                        @Valid @RequestBody UpdateReviewRequest request) {
        return ResponseEntity.ok(reviewService.update(currentUserService.requireCustomer(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reviewService.delete(currentUserService.requireCustomer(), id);
        return ResponseEntity.noContent().build();
    }
}
