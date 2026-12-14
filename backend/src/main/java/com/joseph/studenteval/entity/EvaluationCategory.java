package com.joseph.studenteval.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * A scoring category configured by the administrator, e.g. "Competition Awards".
 * BONUS categories add points, DEDUCTION categories subtract points.
 */
@Getter
@Setter
@Entity
@Table(name = "evaluation_category")
public class EvaluationCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoryType type;

    /** Suggested points when a student applies, and the default value for deduction entry. */
    @Column(nullable = false, precision = 6, scale = 2)
    private java.math.BigDecimal defaultPoints = java.math.BigDecimal.ZERO;

    /** Percentage weight of the category inside the bonus total, e.g. 30.00 means 30%. */
    @Column(nullable = false, precision = 6, scale = 2)
    private java.math.BigDecimal weight = java.math.BigDecimal.ZERO;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    public enum CategoryType {
        BONUS,
        DEDUCTION
    }
}
