package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.studytracker.dto.response.RankingResponseDTO.Entry;

class WeeklySummaryJobTest {

    private static Entry entry(int position, long id, String name, long minutes) {
        return new Entry(position, id, name, minutes, 0, false, null, null);
    }

    @Test
    void summaryComparesWithLastWeekAndSaysWhoIsAhead() {
        List<Entry> entries = List.of(entry(1, 1L, "Jonas Emanuel", 780), entry(2, 2L, "Allan", 720), entry(3, 3L, "Bia", 60));
        assertThat(WeeklySummaryJob.message(entries.get(1), entries, 600, true))
                .isEqualTo("📊 Sua semana: 12h estudados (+20% vs. a anterior), 2º lugar no ranking. Faltou 1h para passar Jonas.");
        assertThat(WeeklySummaryJob.message(entries.get(0), entries, 0, true))
                .isEqualTo("📊 Sua semana: 13h estudados, 1º lugar no ranking. Você terminou na frente! 👑");
        assertThat(WeeklySummaryJob.message(entry(3, 3L, "Bia", 0), entries, 120, true))
                .isEqualTo("📊 Sua semana: 0min estudados (-100% vs. a anterior). Bora voltar na segunda! 💪");
    }
}
