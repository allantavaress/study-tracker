package com.studytracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.UserStats;

public interface UserStatsRepository extends JpaRepository<UserStats, Long> {
}
