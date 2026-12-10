package com.studytracker.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.studytracker.entity.UserAchievement;

public interface UserAchievementRepository extends JpaRepository<UserAchievement, Long> {

    List<UserAchievement> findByUserIdOrderByUnlockedAtDescIdDesc(Long userId);

    List<UserAchievement> findByUserIdOrderByUnlockedAtDescIdDesc(Long userId, Pageable pageable);
}
