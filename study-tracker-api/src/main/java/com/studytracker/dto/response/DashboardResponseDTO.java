package com.studytracker.dto.response;

import java.util.List;

public record DashboardResponseDTO(
        int currentStreak,
        int longestStreak,
        /** true se a ofensiva esta viva mas hoje ainda nao foi estudado o minimo: ela zera amanha */
        boolean streakAtRisk,
        int minStreakMinutes,
        long studiedMinutesToday,
        long studiedMinutesWeek,
        long questionsToday,
        long questionsWeek,
        List<GoalResponseDTO> activeGoals,
        long completedGoals,
        List<StudyLogResponseDTO> recentLogs,
        List<AchievementResponseDTO> recentAchievements) {
}
