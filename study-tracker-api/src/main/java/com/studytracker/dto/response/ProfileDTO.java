package com.studytracker.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Perfil de um participante do ranking: numeros e conquistas, nunca o que a pessoa estudou
 * (topicos, metas e anotacoes ficam de fora).
 */
public record ProfileDTO(Long userId,
                         String name,
                         @JsonProperty("isCurrentUser") boolean isCurrentUser,
                         int currentStreak,
                         int longestStreak,
                         Integer weekPosition,
                         int participants,
                         long weekMinutes,
                         long monthMinutes,
                         long totalMinutes,
                         int firsts,
                         int lasts,
                         int firstStreak,
                         String firstTitle,
                         String lastTitle,
                         String currentTitle,
                         Map<String, Long> reactionsThisWeek,
                         List<Badge> achievements) {

    public record Badge(String code, String title, String description, String icon, LocalDateTime unlockedAt) {
    }
}
