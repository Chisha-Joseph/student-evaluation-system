package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.ApplicationDtos.ApplicationView;
import com.joseph.studenteval.dto.ApplicationDtos.BatchReviewRequest;
import com.joseph.studenteval.dto.ApplicationDtos.ReviewRequest;
import com.joseph.studenteval.entity.ApplicationStatus;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.service.ReviewService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Two-tier review endpoints. The class representative uses the first-tier pair,
 * the advisor uses the second-tier pair.
 */
@RestController
@RequestMapping("/api/reviews")
@PreAuthorize("hasAnyRole('ADMIN','ADVISOR','REP')")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/first-tier")
    public List<ApplicationView> firstTierQueue(@AuthenticationPrincipal User user,
                                                @RequestParam(required = false) ApplicationStatus status) {
        return reviewService.listFirstTier(user, status);
    }

    @PostMapping("/{id}/first-tier")
    public ApplicationView firstTier(@AuthenticationPrincipal User user,
                                     @PathVariable Long id,
                                     @RequestBody ReviewRequest request) {
        return reviewService.firstTier(user, id, request);
    }

    @GetMapping("/second-tier")
    public List<ApplicationView> secondTierQueue(@AuthenticationPrincipal User user,
                                                 @RequestParam(required = false) ApplicationStatus status) {
        return reviewService.listSecondTier(user, status);
    }

    @PostMapping("/{id}/second-tier")
    public ApplicationView secondTier(@AuthenticationPrincipal User user,
                                      @PathVariable Long id,
                                      @RequestBody ReviewRequest request) {
        return reviewService.secondTier(user, id, request);
    }

    @PostMapping("/second-tier/batch")
    public Map<String, Object> batchSecondTier(@AuthenticationPrincipal User user,
                                               @RequestBody BatchReviewRequest request) {
        int processed = reviewService.batchSecondTier(user, request);
        return Map.of("processed", processed);
    }
}
