package com.joseph.studenteval.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A disciplinary deduction recorded against a student, e.g. 5 points for
 * an attendance violation. {@code points} is always stored as a positive number.
 */
@Getter
@Setter
@Entity
@Table(name = "deduction_record")
public class DeductionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private EvaluationCategory category;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal points;

    @Column(nullable = false, length = 300)
    private String reason;

    @Column(nullable = false, length = 20)
    private String semester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by")
    private User recordedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
