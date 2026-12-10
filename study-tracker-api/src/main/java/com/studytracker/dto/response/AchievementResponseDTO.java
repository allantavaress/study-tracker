package com.studytracker.dto.response;

import java.time.LocalDateTime;

import com.studytracker.entity.Achievement;

public record AchievementResponseDTO(
        String code,
        String title,
        String description,
        String icon,
        boolean unlocked,
        LocalDateTime unlockedAt) {

    public static AchievementResponseDTO unlocked(Achievement a, LocalDateTime unlockedAt) {
        return new AchievementResponseDTO(a.getCode(), a.getTitle(), a.getDescription(), a.getIcon(),
                true, unlockedAt);
    }

    public static AchievementResponseDTO locked(Achievement a) {
        return new AchievementResponseDTO(a.getCode(), a.getTitle(), a.getDescription(), a.getIcon(),
                false, null);
    }
}
