package com.smashpoint.review.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.review.beans.*;
import com.smashpoint.review.beans.AdminReviewView;
import com.smashpoint.review.beans.RejectReviewRequest;
import com.smashpoint.review.beans.ReplyRequest;
import com.smashpoint.review.entities.*;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.repository.*;
import com.smashpoint.review.service.*;
import com.smashpoint.review.service.ReviewService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','MARKETING_MANAGER')")
public class AdminReviewController {

    private final ReviewService reviewService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<AdminReviewView>> search(
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reviewService.adminSearch(status, productId, q, page, size));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<AdminReviewView> approve(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.approve(id, actor()));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<AdminReviewView> reject(@PathVariable Long id,
                                             @Valid @RequestBody RejectReviewRequest request) {
        return ResponseEntity.ok(reviewService.reject(id, request, actor()));
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<AdminReviewView> reply(@PathVariable Long id,
                                            @Valid @RequestBody ReplyRequest request) {
        return ResponseEntity.ok(reviewService.reply(id, request, actor()));
    }

    private String actor() {
        return currentUserService.current().name();
    }
}
