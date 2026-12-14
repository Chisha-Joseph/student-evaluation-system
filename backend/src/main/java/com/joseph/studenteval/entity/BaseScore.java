package com.joseph.studenteval.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Base academic score / conduct base score of one student in one semester.
 * Entered by the advisor or the administrator, one row per (student, semester).
 */
@Getter
@Setter
@Entity
@Table(name = "base_score",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "semester"}))
public class BaseScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(nullable = false, length = 20)
    private String semester;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal academicScore = BigDecimal.ZERO;

    @Column(length = 300)
    private String remark;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entered_by")
    private User enteredBy;

    @Column(nullable = false)
    private LocalDateTime enteredAt = LocalDateTime.now();
}
