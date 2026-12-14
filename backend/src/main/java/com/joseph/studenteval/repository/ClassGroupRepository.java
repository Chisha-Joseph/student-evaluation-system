package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, Long> {

    List<ClassGroup> findByAdvisorId(Long advisorId);

    List<ClassGroup> findByRepresentativeId(Long representativeId);

    List<ClassGroup> findByMajorId(Long majorId);
}
