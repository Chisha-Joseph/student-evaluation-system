package com.joseph.studenteval.controller;

import com.joseph.studenteval.dto.ScoreDtos.Breakdown;
import com.joseph.studenteval.dto.ScoreDtos.ScoreRow;
import com.joseph.studenteval.entity.ClassGroup;
import com.joseph.studenteval.entity.User;
import com.joseph.studenteval.exception.BusinessException;
import com.joseph.studenteval.repository.ClassGroupRepository;
import com.joseph.studenteval.service.ExcelService;
import com.joseph.studenteval.service.ScoreService;
import com.joseph.studenteval.service.ScopeService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Ranking queries and the two Excel exports.
 */
@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ScoreService scoreService;
    private final ExcelService excelService;
    private final ScopeService scopeService;
    private final ClassGroupRepository classGroupRepository;

    public RankingController(ScoreService scoreService,
                             ExcelService excelService,
                             ScopeService scopeService,
                             ClassGroupRepository classGroupRepository) {
        this.scoreService = scoreService;
        this.excelService = excelService;
        this.scopeService = scopeService;
        this.classGroupRepository = classGroupRepository;
    }

    @GetMapping("/class")
    public List<ScoreRow> classRanking(@AuthenticationPrincipal User user,
                                       @RequestParam Long classId,
                                       @RequestParam String semester) {
        scopeService.requireClassVisible(user, classId);
        return scoreService.classRanking(classId, semester);
    }

    @GetMapping("/major")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public List<ScoreRow> majorRanking(@AuthenticationPrincipal User user,
                                       @RequestParam Long majorId,
                                       @RequestParam String semester) {
        return scoreService.majorRanking(majorId, semester);
    }

    @GetMapping("/class/export")
    public ResponseEntity<byte[]> exportClassRanking(@AuthenticationPrincipal User user,
                                                     @RequestParam Long classId,
                                                     @RequestParam String semester) {
        scopeService.requireClassVisible(user, classId);
        ClassGroup group = classGroupRepository.findById(classId)
                .orElseThrow(() -> new BusinessException("Class not found"));
        List<ScoreRow> rows = scoreService.classRanking(classId, semester);
        byte[] file = excelService.classRankingSheet(group.getName(), semester, rows);

        String filename = "ranking-" + group.getName() + "-" + semester + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename, StandardCharsets.UTF_8).build().toString())
                .body(file);
    }

    @GetMapping("/student/export")
    public ResponseEntity<byte[]> exportStudentReport(@AuthenticationPrincipal User user,
                                                      @RequestParam Long studentId,
                                                      @RequestParam String semester) {
        if (user.getRole() == com.joseph.studenteval.entity.Role.STUDENT
                && !user.getId().equals(studentId)) {
            throw new BusinessException("You can only export your own report");
        }
        Breakdown breakdown = scoreService.breakdown(studentId, semester);
        byte[] file = excelService.studentReport(breakdown);

        String filename = "evaluation-report-" + breakdown.studentName() + "-" + semester + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename, StandardCharsets.UTF_8).build().toString())
                .body(file);
    }
}
