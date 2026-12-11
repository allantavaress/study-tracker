package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.studytracker.dto.response.HallOfFameDTO;
import com.studytracker.dto.response.RankingResponseDTO.Entry;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.repository.RankingRepository;
import com.studytracker.service.RankingService.Row;

class RankingServiceTest {

    @Test
    void ordersByMinutesThenStreakThenName() {
        List<Entry> entries = RankingService.rank(List.of(
                new Row(1L, "Pedro", 100, 1),
                new Row(2L, "Allan", 300, 0),
                new Row(3L, "Jonas", 100, 5),
                new Row(4L, "Bia", 100, 1)), 2L);

        assertThat(entries).extracting(Entry::name).containsExactly("Allan", "Jonas", "Bia", "Pedro");
        assertThat(entries).extracting(Entry::isCurrentUser).containsExactly(true, false, false, false);
    }

    @Test
    void tiedEntriesShareThePosition() {
        List<Entry> entries = RankingService.rank(List.of(
                new Row(1L, "A", 50, 2),
                new Row(2L, "B", 40, 1),
                new Row(3L, "C", 40, 1),
                new Row(4L, "D", 0, 0)), 4L);

        assertThat(entries).extracting(Entry::position).containsExactly(1, 2, 2, 4);
    }

    @Test
    void gapsForLeaderAndForOthers() {
        List<Entry> entries = RankingService.rank(List.of(
                new Row(1L, "A", 640, 9),
                new Row(2L, "B", 410, 4),
                new Row(3L, "C", 375, 1)), 3L);

        var me = RankingService.me(entries);
        assertThat(me.position()).isEqualTo(3);
        assertThat(me.gapToNext()).isEqualTo(35);
        assertThat(me.gapToLeader()).isEqualTo(265);

        var leader = RankingService.me(RankingService.rank(List.of(new Row(1L, "A", 640, 9),
                new Row(2L, "B", 410, 4)), 1L));
        assertThat(leader.gapToNext()).isZero();
        assertThat(leader.gapToLeader()).isZero();
    }
    @Test
    void titlesGoToFirstAndLastIncludingTies() {
        List<Entry> entries = RankingService.withTitles(RankingService.rank(List.of(
                new Row(1L, "A", 90, 0),
                new Row(2L, "B", 90, 0),
                new Row(3L, "C", 40, 0),
                new Row(4L, "D", 0, 0),
                new Row(5L, "E", 0, 0)), 1L), "Rei", "Lanterna");

        assertThat(entries).extracting(Entry::title).containsExactly("Rei", "Rei", null, "Lanterna", "Lanterna");
    }

    @Test
    void noTitlesWithoutARealDispute() {
        // Ninguem estudou ainda (segunda de manha)
        assertThat(RankingService.withTitles(RankingService.rank(List.of(
                new Row(1L, "A", 0, 0), new Row(2L, "B", 0, 0)), 1L), "Rei", "Lanterna"))
                .extracting(Entry::title).containsOnlyNulls();
        // Todos empatados
        assertThat(RankingService.withTitles(RankingService.rank(List.of(
                new Row(1L, "A", 30, 1), new Row(2L, "B", 30, 1)), 1L), "Rei", "Lanterna"))
                .extracting(Entry::title).containsOnlyNulls();
        // Sozinho no ranking
        assertThat(RankingService.withTitles(RankingService.rank(List.of(new Row(1L, "A", 30, 1)), 1L), "Rei", "Lanterna"))
                .extracting(Entry::title).containsOnlyNulls();
        // Titulos nao definidos
        assertThat(RankingService.withTitles(RankingService.rank(List.of(
                new Row(1L, "A", 30, 1), new Row(2L, "B", 0, 0)), 1L), null, null))
                .extracting(Entry::title).containsOnlyNulls();
    }

    // ------------------------------------------------ dados em memoria, setas e hall da fama

    private record P(Long getUserId, String getName) implements RankingRepository.Participant {
    }

    private record D(Long getUserId, LocalDate getStudyDate, Long getMinutes) implements RankingRepository.UserDay {
    }

    /** 2026-12-07 e segunda-feira. */
    private static final LocalDate MON = LocalDate.of(2026, 12, 7);

    private static RankingData data(List<D> days) {
        return new RankingData(List.of(new P(1L, "Ana"), new P(2L, "Beto"), new P(3L, "Caio")), days, 15);
    }

    @Test
    void dataSumsPeriodsAndStreaksInMemory() {
        RankingData data = data(List.of(new D(1L, MON, 30L), new D(1L, MON.plusDays(1), 20L), new D(1L, MON.minusDays(1), 10L),
                new D(2L, MON, 5L), new D(9L, MON, 999L)));
        assertThat(data.minutes(1L, MON, MON.plusDays(6))).isEqualTo(50);
        assertThat(data.minutes(1L, null, null)).isEqualTo(60);
        assertThat(data.minutes(3L, null, null)).isZero();
        assertThat(data.contains(9L)).isFalse(); // fora do ranking: ignorado
        assertThat(data.streakAt(1L, MON.plusDays(1))).isEqualTo(2); // domingo (10 min) nao conta: minimo 15
        assertThat(data.streakAt(2L, MON)).isZero();
    }

    @Test
    void positionChangeComparesWithYesterday() {
        // Segunda: Ana 60, Beto 30. Terca: Beto estuda 50 e passa a Ana.
        RankingData data = data(List.of(new D(1L, MON, 60L), new D(2L, MON, 30L), new D(2L, MON.plusDays(1), 50L)));
        LocalDate tuesday = MON.plusDays(1);
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, tuesday);
        List<Entry> entries = RankingService.withPositionChanges(
                RankingService.rank(data.rows(week.from(), week.to(), tuesday), 1L),
                RankingService.previousPositions(data, week, tuesday));
        assertThat(entries).extracting(Entry::name).containsExactly("Beto", "Ana", "Caio");
        assertThat(entries).extracting(Entry::positionChange).containsExactly(1, -1, 0);

        // Segunda-feira: 1o dia da semana, nada para comparar
        RankingPeriodCalculator.Range monWeek = RankingPeriodCalculator.range(RankingPeriod.WEEK, MON);
        assertThat(RankingService.previousPositions(data, monWeek, MON)).isEmpty();
        // Ninguem tinha estudado ate ontem: sem setas
        assertThat(RankingService.previousPositions(data(List.of(new D(1L, tuesday, 30L))), week, tuesday)).isEmpty();
        assertThat(RankingService.withPositionChanges(List.of(), Map.of())).isEmpty();
    }

    @Test
    void hallOfFameCountsClosedWeeksAndFirstPlaceStreak() {
        List<D> days = new ArrayList<>();
        // Semana 1 (3 semanas atras): Ana 1a, Caio ultimo (0)
        days.add(new D(1L, MON.minusWeeks(3), 100L));
        days.add(new D(2L, MON.minusWeeks(3), 50L));
        days.add(new D(3L, MON.minusWeeks(3).plusDays(2), 1L)); // Caio comeca a usar o app
        // Semana 2: Beto 1o, Caio ultimo
        days.add(new D(2L, MON.minusWeeks(2), 90L));
        days.add(new D(1L, MON.minusWeeks(2), 10L));
        // Semana 3 (passada): Beto 1o de novo, Ana e Caio empatados em ultimo (0)
        days.add(new D(2L, MON.minusWeeks(1), 40L));
        // Semana atual (ainda aberta): nao conta
        days.add(new D(3L, MON, 500L));

        HallOfFameDTO hall = RankingService.hallOfFame(data(days), MON.plusDays(2), 1L, "Gênio alfa", "Lanterna");
        assertThat(hall.firstTitle()).isEqualTo("Gênio alfa");
        assertThat(hall.weeks()).hasSize(3);
        assertThat(hall.weeks().get(0).from()).isEqualTo(MON.minusWeeks(1)); // mais recente primeiro
        assertThat(hall.weeks().get(0).first()).extracting(HallOfFameDTO.Person::name).containsExactly("Beto");
        assertThat(hall.weeks().get(0).last()).extracting(HallOfFameDTO.Person::name).containsExactlyInAnyOrder("Ana", "Caio");

        HallOfFameDTO.Standing beto = hall.standings().get(0);
        assertThat(beto.name()).isEqualTo("Beto");
        assertThat(beto.firsts()).isEqualTo(2);
        assertThat(beto.firstStreak()).isEqualTo(2);
        HallOfFameDTO.Standing ana = hall.standings().stream().filter(s -> s.name().equals("Ana")).findFirst().orElseThrow();
        assertThat(ana.firsts()).isEqualTo(1);
        assertThat(ana.firstStreak()).isZero();
        assertThat(ana.lasts()).isEqualTo(1);
        assertThat(ana.isCurrentUser()).isTrue();
        HallOfFameDTO.Standing caio = hall.standings().stream().filter(s -> s.name().equals("Caio")).findFirst().orElseThrow();
        assertThat(caio.lasts()).isEqualTo(3);
    }

    @Test
    void hallOfFameIgnoresPeopleWhoHadNotStartedYet() {
        // Caio so comeca na semana passada: nao vira ultimo da semana anterior
        List<D> days = List.of(new D(1L, MON.minusWeeks(2), 100L), new D(2L, MON.minusWeeks(2), 50L),
                new D(3L, MON.minusWeeks(1), 20L), new D(1L, MON.minusWeeks(1), 10L));
        HallOfFameDTO hall = RankingService.hallOfFame(data(days), MON, null, null, null);
        assertThat(hall.weeks().get(1).last()).extracting(HallOfFameDTO.Person::name).containsExactly("Beto");
        // Semana passada: Beto (0) e o ultimo, Caio o primeiro
        assertThat(hall.weeks().get(0).first()).extracting(HallOfFameDTO.Person::name).containsExactly("Caio");
        assertThat(hall.weeks().get(0).last()).extracting(HallOfFameDTO.Person::name).containsExactly("Beto");
        assertThat(RankingService.hallOfFame(data(List.of()), MON, null, null, null).weeks()).isEmpty();
    }
}
