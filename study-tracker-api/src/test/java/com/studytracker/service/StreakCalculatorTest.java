package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.studytracker.service.StreakCalculator.Snapshot;

/** Cenarios de virada de dia para a regra de ofensiva. */
class StreakCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static LocalDate d(int day) {
        return LocalDate.of(2026, 12, day);
    }

    @Test
    void noStudyMeansNoStreak() {
        assertThat(StreakCalculator.compute(List.of(), TODAY)).isEqualTo(Snapshot.EMPTY);
    }

    @Test
    void firstStudyTodayStartsStreakAtOne() {
        Snapshot s = StreakCalculator.compute(List.of(d(10)), TODAY);

        assertThat(s.current()).isEqualTo(1);
        assertThat(s.longest()).isEqualTo(1);
        assertThat(s.lastStudyDate()).isEqualTo(d(10));
    }

    @Test
    void consecutiveDaysIncrementTheStreak() {
        Snapshot s = StreakCalculator.compute(List.of(d(7), d(8), d(9), d(10)), TODAY);

        assertThat(s.current()).isEqualTo(4);
        assertThat(s.longest()).isEqualTo(4);
    }

    @Test
    void severalSessionsOnTheSameDayDoNotDuplicate() {
        Snapshot s = StreakCalculator.compute(List.of(d(9), d(10), d(10), d(10)), TODAY);

        assertThat(s.current()).isEqualTo(2);
    }

    @Test
    void studyingOnlyYesterdayKeepsStreakAliveUntilTheDayEnds() {
        Snapshot s = StreakCalculator.compute(List.of(d(8), d(9)), TODAY);

        assertThat(s.current()).isEqualTo(2);
    }

    @Test
    void missingAFullDayResetsCurrentButKeepsRecord() {
        // Estudou 3 a 7 (5 dias) e depois parou: hoje (10) ja passou de "ontem" (9).
        Snapshot s = StreakCalculator.compute(List.of(d(3), d(4), d(5), d(6), d(7)), TODAY);

        assertThat(s.current()).isZero();
        assertThat(s.longest()).isEqualTo(5);
        assertThat(s.lastStudyDate()).isEqualTo(d(7));
    }

    @Test
    void gapInTheMiddleSplitsRuns() {
        Snapshot s = StreakCalculator.compute(List.of(d(1), d(2), d(3), d(4), d(8), d(9), d(10)), TODAY);

        assertThat(s.current()).isEqualTo(3);
        assertThat(s.longest()).isEqualTo(4);
    }

    @Test
    void dayRolloverAtMidnight() {
        List<LocalDate> days = List.of(d(9), d(10));

        // No dia 10 a ofensiva e 2; virou o dia (11) sem estudar: ainda 2 (vivo ate o fim do dia 11).
        assertThat(StreakCalculator.compute(days, d(10)).current()).isEqualTo(2);
        assertThat(StreakCalculator.compute(days, d(11)).current()).isEqualTo(2);
        // Dia 12 sem ter estudado no 11: reinicia.
        assertThat(StreakCalculator.compute(days, d(12)).current()).isZero();
    }

    @Test
    void crossesMonthAndYearBoundaries() {
        List<LocalDate> days = List.of(LocalDate.of(2026, 12, 30), LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1));

        assertThat(StreakCalculator.compute(days, LocalDate.of(2027, 1, 1)).current()).isEqualTo(3);
    }

    @Test
    void backdatedEntryFillingAGapMergesStreaks() {
        // Estudou 8 e 10; depois lancou retroativamente o dia 9.
        assertThat(StreakCalculator.compute(List.of(d(8), d(10)), TODAY).current()).isEqualTo(1);
        assertThat(StreakCalculator.compute(List.of(d(8), d(9), d(10)), TODAY).current()).isEqualTo(3);
    }
}
