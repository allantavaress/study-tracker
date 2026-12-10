package com.studytracker.dto.response;

import java.util.List;

public record ImportResultDTO(
        int goalsImported,
        int studyLogsImported,
        List<AchievementResponseDTO> newAchievements) {
}
