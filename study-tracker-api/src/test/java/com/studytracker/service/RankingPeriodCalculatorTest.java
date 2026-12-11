package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.studytracker.enums.RankingPeriod;

class RankingPeriodCalculatorTest {

    @Test
    void weekGoesFromMondayToSunday() {
        var range = RankingPeriodCalculator.range(RankingPeriod.WEEK, LocalDate.of(2026, 12, 10));
        assertThat(range.from()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(range.to()).isEqualTo(LocalDate.of(2026, 12, 13));
        // Segunda e domingo pertencem a propria semana
        assertThat(RankingPeriodCalculator.range(RankingPeriod.WEEK, LocalDate.of(2026, 12, 7)).from())
                .isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(RankingPeriodCalculator.range(RankingPeriod.WEEK, LocalDate.of(2026, 12, 13)).to())
                .isEqualTo(LocalDate.of(2026, 12, 13));
    }

    @Test
    void weekCrossingMonthAndYear() {
        var range = RankingPeriodCalculator.range(RankingPeriod.WEEK, LocalDate.of(2027, 1, 1)); // sexta
        assertThat(range.from()).isEqualTo(LocalDate.of(2026, 12, 28));
        assertThat(range.to()).isEqualTo(LocalDate.of(2027, 1, 3));
    }

    @Test
    void monthCoversWholeMonthIncludingLeapFebruary() {
        var dec = RankingPeriodCalculator.range(RankingPeriod.MONTH, LocalDate.of(2026, 12, 31));
        assertThat(dec.from()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(dec.to()).isEqualTo(LocalDate.of(2026, 12, 31));
        var feb = RankingPeriodCalculator.range(RankingPeriod.MONTH, LocalDate.of(2028, 2, 10));
        assertThat(feb.to()).isEqualTo(LocalDate.of(2028, 2, 29));
    }

    @Test
    void allHasNoLimits() {
        var all = RankingPeriodCalculator.range(RankingPeriod.ALL, LocalDate.of(2026, 12, 10));
        assertThat(all.from()).isNull();
        assertThat(all.to()).isNull();
    }
}
