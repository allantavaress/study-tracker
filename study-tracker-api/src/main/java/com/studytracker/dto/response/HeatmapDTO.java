package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;

/**
 * Mapa de calor dos estudos: um item por dia do periodo (inclusive dias sem estudo).
 * level: 0 = nada, 1 = estudou mas nao bateu o minimo da ofensiva, 2 = ate 1h, 3 = ate 2h, 4 = mais de 2h.
 */
public record HeatmapDTO(
        LocalDate startDate,
        LocalDate endDate,
        int minStreakMinutes,
        int activeDays,
        long totalMinutes,
        List<Day> days) {

    public record Day(LocalDate date, long minutes, long questions, int level, boolean countsForStreak) {
    }
}
