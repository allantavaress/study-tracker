package com.studytracker.dto.request;

import com.studytracker.enums.ChallengeMetric;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** target: minutos (MINUTES) ou questoes (QUESTIONS). nextWeek: cria para a proxima semana. */
public record ChallengeRequestDTO(
        @NotBlank(message = "Dê um nome ao desafio")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres")
        String title,
        @NotNull(message = "Escolha o que o desafio mede")
        ChallengeMetric metric,
        @NotNull(message = "Informe a meta do desafio")
        @Positive(message = "A meta deve ser maior que zero")
        @Max(value = 100000, message = "Meta grande demais")
        Integer target,
        Boolean nextWeek) {
}
