package com.studytracker.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.studytracker.enums.RankingPeriod;

/**
 * Placar entre os usuarios. Por privacidade, expoe so nome, minutos e ofensiva de cada um:
 * nunca e-mail, metas, topicos, anotacoes ou sessoes.
 */
public record RankingResponseDTO(RankingPeriod period,
                                 LocalDate from,
                                 LocalDate to,
                                 OffsetDateTime generatedAt,
                                 List<Entry> entries,
                                 Me me,
                                 GroupGoal groupGoal) {

    /**
     * title = titulo do 1o ou do ultimo lugar (ou nulo). positionChange = posicoes ganhas desde ontem
     * (positivo subiu, negativo desceu, 0 igual; nulo quando nao ha como comparar, ex.: 1o dia do periodo).
     */
    public record Entry(int position,
                        Long userId,
                        String name,
                        long minutes,
                        int currentStreak,
                        @JsonProperty("isCurrentUser") boolean isCurrentUser,
                        String title,
                        Integer positionChange) {

        public Entry withTitle(String newTitle) {
            return new Entry(position, userId, name, minutes, currentStreak, isCurrentUser, newTitle, positionChange);
        }

        public Entry withPositionChange(Integer change) {
            return new Entry(position, userId, name, minutes, currentStreak, isCurrentUser, title, change);
        }
    }

    /** Situacao do usuario logado: gapToNext = minutos ate quem esta logo acima (0 para o lider). */
    public record Me(int position, long minutes, long gapToNext, long gapToLeader) {
    }

    /** Meta semanal do grupo (sempre a semana atual, qualquer que seja o periodo consultado). */
    public record GroupGoal(int targetMinutes, long totalMinutes, LocalDate from, LocalDate to) {
    }
}
