package com.joseph.studenteval.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A student's application for bonus points, reviewed in two tiers.
 */
@Getter
@Setter
@Entity
@Table(name = "bonus_application")
public class BonusApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private EvaluationCategory category;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 1000)
    private String description;

    /** Points requested by the student. */
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal requestedPoints;

    /** Points finally confirmed by the advisor (second tier). */
    @Column(precision = 6, scale = 2)
    private BigDecimal approvedPoints;

    /** Relative URL of the uploaded evidence, e.g. /uploads/xxx.pdf */
    @Column(length = 300)
    private String attachmentUrl;

    @Column(length = 200)
    private String attachmentName;

    @Column(nullable = false, length = 20)
    private String semester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.PENDING_REP;

    @Column(length = 500)
    private String repComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rep_reviewer_id")
    private User repReviewer;

    private LocalDateTime repReviewedAt;

    @Column(length = 500)
    private String advisorComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advisor_reviewer_id")
    private User advisorReviewer;

    private LocalDateTime advisorReviewedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
