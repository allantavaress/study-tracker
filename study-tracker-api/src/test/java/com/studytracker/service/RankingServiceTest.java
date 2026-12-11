package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.studytracker.dto.response.RankingResponseDTO.Entry;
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
}
