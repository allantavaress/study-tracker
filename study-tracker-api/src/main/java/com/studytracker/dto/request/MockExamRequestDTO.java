package com.studytracker.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record MockExamRequestDTO(
        @NotBlank(message = "Dê um nome ao simulado")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres")
        String title,
        @NotNull(message = "Informe a data do simulado")
        LocalDate examDate,
        @NotNull(message = "Informe o total de questões")
        @Positive(message = "O total de questões deve ser maior que zero")
        @Max(value = 10000, message = "Total de questões grande demais")
        Integer totalQuestions,
        @NotNull(message = "Informe os acertos")
        @PositiveOrZero(message = "Os acertos não podem ser negativos")
        Integer correctAnswers,
        @Positive(message = "O tempo de prova deve ser maior que zero")
        @Max(value = 1440, message = "Tempo de prova grande demais")
        Integer durationMinutes,
        @Size(max = 5000, message = "As anotações devem ter no máximo 5000 caracteres")
        String notes) {
}
