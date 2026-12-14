package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.Major;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MajorRepository extends JpaRepository<Major, Long> {

    boolean existsByCode(String code);
}
