package com.studytracker.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScheduleItemRequestDTO(
        @NotBlank(message = "Informe a matéria")
        @Size(max = 80, message = "A matéria deve ter no máximo 80 caracteres")
        String subject,

        /** Meta opcional ligada a esta materia. */
        Long goalId,

        /** 1 = segunda ... 7 = domingo. Obrigatorio no modo SEMANAL, ignorado no SEQUENCIAL. */
        @Min(value = 1, message = "Dia da semana inválido")
        @Max(value = 7, message = "Dia da semana inválido")
        Integer dayOfWeek) {
}
