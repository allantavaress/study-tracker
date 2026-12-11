package com.studytracker.dto.response;

import java.util.List;

/** scheduleImported: o arquivo tinha cronograma e ele substituiu o atual. */
public record ImportResultDTO(
        int goalsImported,
        int studyLogsImported,
        boolean scheduleImported,
        List<AchievementResponseDTO> newAchievements) {
}
