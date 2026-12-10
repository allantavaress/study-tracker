package com.studytracker.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.studytracker.enums.MetricType;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GoalRequestDTO(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 150, message = "O título deve ter no máximo 150 caracteres")
        String title,

        @NotBlank(message = "A categoria é obrigatória")
        @Size(max = 80, message = "A categoria deve ter no máximo 80 caracteres")
        String category,

        @NotNull(message = "O tipo de métrica é obrigatório (HORAS ou QUESTOES)")
        MetricType metricType,

        @NotNull(message = "O valor alvo é obrigatório")
        @Positive(message = "O valor alvo deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Valor alvo fora do limite permitido")
        BigDecimal targetValue,

        LocalDate deadline) {
}
