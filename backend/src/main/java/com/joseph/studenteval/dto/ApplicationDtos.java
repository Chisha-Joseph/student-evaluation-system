package com.joseph.studenteval.dto;

import com.joseph.studenteval.entity.ApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Payloads of the bonus application workflow and its two review tiers.
 */
public final class ApplicationDtos {

    private ApplicationDtos() {
    }

    public record ApplicationRequest(
            Long categoryId,
            String title,
            String description,
            BigDecimal requestedPoints,
            String semester,
            String attachmentUrl,
            String attachmentName) {
    }

    public record ApplicationView(
            Long id,
            Long studentId,
            String studentName,
            String studentNo,
            Long classId,
            String className,
            Long categoryId,
            String categoryName,
            String title,
            String description,
            BigDecimal requestedPoints,
            BigDecimal approvedPoints,
            String attachmentUrl,
            String attachmentName,
            String semester,
            ApplicationStatus status,
            String statusLabel,
            String repComment,
            String repReviewerName,
            LocalDateTime repReviewedAt,
            String advisorComment,
            String advisorReviewerName,
            LocalDateTime advisorReviewedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    public record ReviewRequest(String action, String comment, BigDecimal approvedPoints) {
    }

    public record BatchReviewRequest(List<Long> ids, String action, String comment) {
    }

    public record ReviewLogView(String stage, String action, String comment, String reviewerName, LocalDateTime createdAt) {
    }
}
