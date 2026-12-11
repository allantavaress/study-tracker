package com.studytracker.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Meta semanal do grupo em minutos; nulo ou 0 = sem meta. Teto: 7 dias x 24 h x 50 pessoas. */
public record GroupGoalRequestDTO(
        @Min(value = 0, message = "A meta não pode ser negativa")
        @Max(value = 504000, message = "Meta grande demais") Integer minutes) {
}
