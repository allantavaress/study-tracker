package com.studytracker.enums;

/**
 * Forma de seguir o cronograma.
 * SEMANAL: cada materia tem dia fixo (segunda = Matematica, terca = Portugues...).
 * SEQUENCIAL: as materias seguem uma fila; perdeu um dia, a mesma materia fica para o proximo.
 */
public enum ScheduleMode {
    SEMANAL,
    SEQUENCIAL
}
