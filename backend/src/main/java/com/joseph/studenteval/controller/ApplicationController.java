package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.ApplicationDtos.ApplicationRequest;
import com.joseph.studenteval.dto.ApplicationDtos.ApplicationView;
import com.joseph.studenteval.dto.ApplicationDtos.ReviewLogView;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.service.ApplicationService;
import com.joseph.studenteval.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final ReviewService reviewService;

    public ApplicationController(ApplicationService applicationService, ReviewService reviewService) {
        this.applicationService = applicationService;
        this.reviewService = reviewService;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationView> mine(@AuthenticationPrincipal User user,
                                      @RequestParam(required = false) String semester) {
        return applicationService.listMine(user, semester);
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationView create(@AuthenticationPrincipal User user,
                                  @RequestBody ApplicationRequest request) {
        return applicationService.create(user, request);
    }

    @PutMapping("/{id}/resubmit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationView resubmit(@AuthenticationPrincipal User user,
                                    @PathVariable Long id,
                                    @RequestBody ApplicationRequest request) {
        return applicationService.resubmit(user, id, request);
    }

    @GetMapping("/{id}")
    public ApplicationView get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return applicationService.get(user, id);
    }

    @GetMapping("/{id}/logs")
    public List<ReviewLogView> logs(@PathVariable Long id) {
        return reviewService.logs(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('STUDENT')")
    public void delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        applicationService.delete(user, id);
    }
}
