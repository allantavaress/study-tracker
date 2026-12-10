package com.studytracker.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.studytracker.entity.StudyLog;

public record StudyLogResponseDTO(
        Long id,
        Long goalId,
        String goalTitle,
        String goalCategory,
        LocalDate studyDate,
        int durationMinutes,
        int questionsDone,
        int questionsRight,
        String topic,
        String notes,
        LocalDateTime createdAt) {

    public static StudyLogResponseDTO from(StudyLog log) {
        return new StudyLogResponseDTO(
                log.getId(),
                log.getGoal().getId(),
                log.getGoal().getTitle(),
                log.getGoal().getCategory(),
                log.getStudyDate(),
                log.getDurationMinutes(),
                log.getQuestionsDone() == null ? 0 : log.getQuestionsDone(),
                log.getQuestionsRight() == null ? 0 : log.getQuestionsRight(),
                log.getTopic(),
                log.getNotes(),
                log.getCreatedAt());
    }
}
