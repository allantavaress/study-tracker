package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Semanas ja fechadas: quem terminou em 1o e em ultimo (com os participantes atuais), mais as contagens.
 * Semanas sem disputa (menos de 2 pessoas, ninguem estudou ou todos empatados) nao entram.
 */
public record HallOfFameDTO(String firstTitle, String lastTitle, List<Week> weeks, List<Standing> standings) {

    public record Person(Long userId, String name, long minutes) {
    }

    public record Week(LocalDate from, LocalDate to, List<Person> first, List<Person> last) {
    }

    /** firstStreak = semanas seguidas em 1o terminando na ultima semana fechada. */
    public record Standing(Long userId,
                           String name,
                           int firsts,
                           int lasts,
                           int firstStreak,
                           @JsonProperty("isCurrentUser") boolean isCurrentUser) {
    }
}
