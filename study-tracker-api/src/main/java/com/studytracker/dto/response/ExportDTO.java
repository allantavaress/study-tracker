package com.studytracker.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.studytracker.dto.request.ScheduleBackupDTO;

/** Backup completo. schedule e null quando o usuario nao tem cronograma. */
public record ExportDTO(
        LocalDateTime exportedAt,
        List<GoalResponseDTO> goals,
        List<StudyLogResponseDTO> studyLogs,
        ScheduleBackupDTO schedule,
        List<MockExamDTO> mockExams) {
}
