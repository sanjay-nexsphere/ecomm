package com.smashpoint.review.controller;

import com.smashpoint.review.beans.*;
import com.smashpoint.review.beans.ReviewPage;
import com.smashpoint.review.entities.*;
import com.smashpoint.review.repository.*;
import com.smashpoint.review.service.*;
import com.smashpoint.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products/{slug}/reviews")
@RequiredArgsConstructor
public class ProductReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<ReviewPage> reviews(@PathVariable String slug,
                                         @RequestParam(defaultValue = "newest") String sort,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(reviewService.productReviews(slug, sort, page, size));
    }
}
