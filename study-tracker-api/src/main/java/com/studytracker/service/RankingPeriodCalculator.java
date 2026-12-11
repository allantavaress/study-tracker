package com.studytracker.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import com.studytracker.enums.RankingPeriod;

/**
 * Intervalo de datas de cada periodo do ranking. "Hoje" vem do Clock da aplicacao
 * (fuso app.zone, America/Sao_Paulo), o mesmo usado pela ofensiva.
 */
public final class RankingPeriodCalculator {

    /** Intervalo inclusivo; from/to nulos significam "sem limite" (periodo ALL). */
    public record Range(LocalDate from, LocalDate to) {
    }

    private RankingPeriodCalculator() {
    }

    public static Range range(RankingPeriod period, LocalDate today) {
        return switch (period) {
            case WEEK -> {
                LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                yield new Range(monday, monday.plusDays(6));
            }
            case MONTH -> new Range(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()));
            case ALL -> new Range(null, null);
        };
    }
}
