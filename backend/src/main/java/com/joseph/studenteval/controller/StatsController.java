package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.ScoreDtos.StatsOverview;
import com.joseph.studenteval.service.ScoreService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final ScoreService scoreService;

    public StatsController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','REP')")
    public StatsOverview overview() {
        return scoreService.stats();
    }
}
