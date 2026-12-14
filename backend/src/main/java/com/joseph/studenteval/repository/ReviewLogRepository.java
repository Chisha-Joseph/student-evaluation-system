package com.joseph.studenteval.repository;

import com.joseph.studenteval.entity.ReviewLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewLogRepository extends JpaRepository<ReviewLog, Long> {

    List<ReviewLog> findByApplicationIdOrderByCreatedAtAsc(Long applicationId);
}
