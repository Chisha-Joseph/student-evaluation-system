package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.DeductionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface DeductionRecordRepository extends JpaRepository<DeductionRecord, Long> {

    List<DeductionRecord> findByStudentIdAndSemesterOrderByCreatedAtDesc(Long studentId, String semester);

    List<DeductionRecord> findByStudent_ClassGroup_IdAndSemesterOrderByCreatedAtDesc(Long classGroupId, String semester);

    @Query("""
            select coalesce(sum(d.points), 0)
            from DeductionRecord d
            where d.student.id = :studentId and d.semester = :semester
            """)
    BigDecimal sumDeduction(@Param("studentId") Long studentId, @Param("semester") String semester);
}
