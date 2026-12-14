package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.ApplicationStatus;
import com.joseph.studenteval.entity.BonusApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface BonusApplicationRepository extends JpaRepository<BonusApplication, Long> {

    List<BonusApplication> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<BonusApplication> findByStudentIdAndSemesterOrderByCreatedAtDesc(Long studentId, String semester);

    List<BonusApplication> findByStudent_ClassGroup_IdAndStatusOrderByCreatedAtAsc(Long classGroupId, ApplicationStatus status);

    List<BonusApplication> findByStudent_ClassGroup_IdInAndStatusOrderByCreatedAtAsc(Collection<Long> classGroupIds, ApplicationStatus status);

    List<BonusApplication> findByStudent_ClassGroup_IdAndSemesterOrderByCreatedAtDesc(Long classGroupId, String semester);

    List<BonusApplication> findByStatusOrderByCreatedAtAsc(ApplicationStatus status);

    long countByStatus(ApplicationStatus status);

    /** Sum of approved bonus points of one student in a semester. */
    @Query("""
            select coalesce(sum(coalesce(a.approvedPoints, a.requestedPoints)), 0)
            from BonusApplication a
            where a.student.id = :studentId
              and a.semester = :semester
              and a.status = com.joseph.studenteval.entity.ApplicationStatus.ADVISOR_APPROVED
            """)
    BigDecimal sumApprovedBonus(@Param("studentId") Long studentId, @Param("semester") String semester);

    @Query("""
            select a from BonusApplication a
            where a.student.id = :studentId
              and a.semester = :semester
              and a.status = com.joseph.studenteval.entity.ApplicationStatus.ADVISOR_APPROVED
            """)
    List<BonusApplication> findApprovedOf(@Param("studentId") Long studentId, @Param("semester") String semester);
}
