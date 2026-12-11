package com.studytracker.dto.response;

import com.studytracker.entity.MockExam;

import java.time.LocalDate;

/** percentage: acertos / total * 100, com uma casa. */
public record MockExamDTO(Long id,
                          String title,
                          LocalDate examDate,
                          int totalQuestions,
                          int correctAnswers,
                          Integer durationMinutes,
                          String notes,
                          double percentage) {

    public static MockExamDTO from(MockExam e) {
        double pct = Math.round(e.getCorrectAnswers() * 1000.0 / e.getTotalQuestions()) / 10.0;
        return new MockExamDTO(e.getId(), e.getTitle(), e.getExamDate(), e.getTotalQuestions(), e.getCorrectAnswers(),
                e.getDurationMinutes(), e.getNotes(), pct);
    }
}
