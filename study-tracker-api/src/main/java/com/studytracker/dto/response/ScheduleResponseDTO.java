package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.studytracker.enums.ScheduleMode;

/**
 * Cronograma e situacao atual.
 *
 * @param todayItems      o que estudar hoje: no SEMANAL, as materias do dia (com done); no SEQUENCIAL, a materia da vez
 * @param week            so no SEMANAL: a semana atual (segunda a domingo), dia a dia, com o que ja foi feito
 * @param currentPosition so no SEQUENCIAL: indice em items da materia da vez
 * @param completedCycles so no SEQUENCIAL: voltas completas na fila
 */
public record ScheduleResponseDTO(
        ScheduleMode mode,
        LocalDate today,
        List<Item> items,
        List<Entry> todayItems,
        List<Day> week,
        Integer currentPosition,
        Integer completedCycles) {

    public record Item(Long id, int position, String subject, Long goalId, String goalTitle, Integer dayOfWeek) {
    }

    /** Materia em um dia: done = ha sessao registrada nesse dia que casa com ela. */
    public record Entry(Long itemId, String subject, Long goalId, boolean done) {
    }

    public record Day(LocalDate date, int dayOfWeek, List<Entry> entries) {
    }
}
