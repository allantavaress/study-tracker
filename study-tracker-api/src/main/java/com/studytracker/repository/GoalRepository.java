package com.studytracker.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.Goal;
import com.studytracker.enums.GoalStatus;

public interface GoalRepository extends JpaRepository<Goal, Long> {

    List<Goal> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    List<Goal> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, GoalStatus status);

    Optional<Goal> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndStatus(Long userId, GoalStatus status);
}
