package com.joseph.studenteval.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Scoring, ranking and breakdown payloads.
 */
public final class ScoreDtos {

    private ScoreDtos() {
    }

    public record BaseScoreRequest(Long studentId, String semester, BigDecimal academicScore, String remark) {
    }

    public record DeductionRequest(Long studentId, String semester, Long categoryId, BigDecimal points, String reason) {
    }

    public record DeductionView(
            Long id,
            Long studentId,
            String studentName,
            String studentNo,
            String categoryName,
            BigDecimal points,
            String reason,
            String semester,
            String recordedByName) {
    }

    /** One row of a ranking table. */
    public record ScoreRow(
            Long studentId,
            String studentNo,
            String studentName,
            String className,
            BigDecimal baseScore,
            BigDecimal bonusPoints,
            BigDecimal deductionPoints,
            BigDecimal totalScore,
            int rank) {
    }

    public record BonusItem(String categoryName, String title, BigDecimal points, String statusLabel) {
    }

    public record DeductionItem(String categoryName, String reason, BigDecimal points) {
    }

    /** Itemised view used by the individual report and the student's own score page. */
    public record Breakdown(
            Long studentId,
            String studentNo,
            String studentName,
            String className,
            String majorName,
            String semester,
            BigDecimal baseScore,
            BigDecimal bonusPoints,
            BigDecimal deductionPoints,
            BigDecimal totalScore,
            int classRank,
            int majorRank,
            long classSize,
            long majorSize,
            List<BonusItem> bonusItems,
            List<DeductionItem> deductionItems) {
    }

    public record StatsOverview(
            long students,
            long advisors,
            long representatives,
            long pendingFirstTier,
            long pendingSecondTier,
            long approvedApplications,
            long rejectedApplications,
            long classCount,
            long majorCount) {
    }
}
