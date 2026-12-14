package com.joseph.studenteval.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * An administrative class. It owns its class representative and the advisor
 * responsible for second-tier review, which is how data isolation works:
 * a representative only sees applications from {@code this} class.
 */
@Getter
@Setter
@Entity
@Table(name = "class_group")
public class ClassGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(length = 20)
    private String grade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "major_id", nullable = false)
    private Major major;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advisor_id")
    private User advisor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "representative_id")
    private User representative;
}
