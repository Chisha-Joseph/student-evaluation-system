package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.ScoreDtos.*;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.service.ScoreService;
import com.joseph.studenteval.service.ScopeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Base score and deduction entry, personal breakdown and dashboard statistics.
 */
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreService scoreService;
    private final ScopeService scopeService;

    public ScoreController(ScoreService scoreService, ScopeService scopeService) {
        this.scoreService = scoreService;
        this.scopeService = scopeService;
    }

    @GetMapping("/class/{classId}/students")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','REP')")
    public List<ScoreRow> classStudents(@AuthenticationPrincipal User user,
                                        @PathVariable Long classId,
                                        @RequestParam String semester) {
        scopeService.requireClassVisible(user, classId);
        return scoreService.listStudentsWithBase(classId, semester);
    }

    @PostMapping("/base")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public Map<String, String> saveBaseScores(@AuthenticationPrincipal User user,
                                              @RequestBody List<BaseScoreRequest> requests) {
        scoreService.saveBaseScores(user, requests);
        return Map.of("message", "Base scores saved");
    }

    @GetMapping("/deductions")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public List<DeductionView> deductions(@AuthenticationPrincipal User user,
                                          @RequestParam Long classId,
                                          @RequestParam String semester) {
        scopeService.requireClassVisible(user, classId);
        return scoreService.listDeductions(classId, semester);
    }

    @PostMapping("/deductions")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public DeductionView addDeduction(@AuthenticationPrincipal User user,
                                      @RequestBody DeductionRequest request) {
        return scoreService.addDeduction(user, request);
    }

    @DeleteMapping("/deductions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public void deleteDeduction(@PathVariable Long id) {
        scoreService.deleteDeduction(id);
    }

    /** The logged-in student's own itemised result. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public Breakdown myBreakdown(@AuthenticationPrincipal User user,
                                 @RequestParam String semester) {
        return scoreService.breakdown(user.getId(), semester);
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','REP')")
    public Breakdown studentBreakdown(@AuthenticationPrincipal User user,
                                      @PathVariable Long studentId,
                                      @RequestParam String semester) {
        return scoreService.breakdown(studentId, semester);
    }
}
