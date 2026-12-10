package com.studytracker.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record StudyLogRequestDTO(
        @NotNull(message = "A meta é obrigatória")
        Long goalId,

        @NotNull(message = "A data do estudo é obrigatória")
        LocalDate studyDate,

        @NotNull(message = "A duração em minutos é obrigatória")
        @Positive(message = "A duração deve ser maior que zero")
        Integer durationMinutes,

        @PositiveOrZero(message = "A quantidade de questões não pode ser negativa")
        Integer questionsDone,

        @PositiveOrZero(message = "A quantidade de acertos não pode ser negativa")
        Integer questionsRight,

        @NotBlank(message = "O tópico é obrigatório")
        @Size(max = 150, message = "O tópico deve ter no máximo 150 caracteres")
        String topic,

        @Size(max = 5000, message = "As anotações devem ter no máximo 5000 caracteres")
        String notes) {
}
