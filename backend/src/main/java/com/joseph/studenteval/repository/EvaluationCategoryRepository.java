package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.EvaluationCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationCategoryRepository extends JpaRepository<EvaluationCategory, Long> {

    List<EvaluationCategory> findByActiveTrueOrderByIdAsc();

    List<EvaluationCategory> findByTypeAndActiveTrueOrderByIdAsc(EvaluationCategory.CategoryType type);
}
