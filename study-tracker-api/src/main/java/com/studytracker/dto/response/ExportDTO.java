package com.studytracker.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ExportDTO(
        LocalDateTime exportedAt,
        List<GoalResponseDTO> goals,
        List<StudyLogResponseDTO> studyLogs) {
}
