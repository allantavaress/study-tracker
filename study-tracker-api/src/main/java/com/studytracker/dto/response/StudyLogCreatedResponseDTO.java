package com.studytracker.dto.response;

import java.math.BigDecimal;
import java.util.List;

import com.studytracker.enums.GoalStatus;

/** Retorno do POST /api/study-logs: registro salvo + feedback de gamificacao. */
public record StudyLogCreatedResponseDTO(
        StudyLogResponseDTO studyLog,
        double goalProgressPercentage,
        BigDecimal goalCurrentValue,
        GoalStatus goalStatus,
        boolean goalCompleted,
        boolean streakIncreased,
        int currentStreak,
        String encouragementMessage,
        List<AchievementResponseDTO> newAchievements) {
}
