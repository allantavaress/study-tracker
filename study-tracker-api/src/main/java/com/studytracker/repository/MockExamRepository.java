package com.studytracker.repository;

import com.studytracker.entity.MockExam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MockExamRepository extends JpaRepository<MockExam, Long> {

    List<MockExam> findByUserIdOrderByExamDateAscIdAsc(Long userId);

    Optional<MockExam> findByIdAndUserId(Long id, Long userId);

    void deleteByUserId(Long userId);
}
