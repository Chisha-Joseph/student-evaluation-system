package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.BaseScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BaseScoreRepository extends JpaRepository<BaseScore, Long> {

    Optional<BaseScore> findByStudentIdAndSemester(Long studentId, String semester);

    List<BaseScore> findByStudent_ClassGroup_IdAndSemester(Long classGroupId, String semester);

    List<BaseScore> findBySemester(String semester);
}
