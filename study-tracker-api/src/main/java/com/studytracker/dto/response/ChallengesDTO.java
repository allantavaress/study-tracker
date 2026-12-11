package com.studytracker.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.studytracker.enums.ChallengeMetric;

import java.time.LocalDate;
import java.util.List;

/** Desafios da semana atual com o progresso de cada participante. */
public record ChallengesDTO(LocalDate from, LocalDate to, List<Item> items) {

    public record Item(Long id,
                       String title,
                       ChallengeMetric metric,
                       int target,
                       long myValue,
                       boolean myDone,
                       int completedCount,
                       List<Progress> participants) {
    }

    public record Progress(Long userId,
                           String name,
                           long value,
                           boolean done,
                           @JsonProperty("isCurrentUser") boolean isCurrentUser) {
    }
}
