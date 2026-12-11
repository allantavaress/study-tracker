package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Revisoes para fazer hoje (incluindo atrasadas) e as proximas. */
public record ReviewsDTO(List<Item> due, List<Item> upcoming) {

    public record Item(Long id, Long studyLogId, String topic, int intervalDays, LocalDate dueDate) {
    }
}
