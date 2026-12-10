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
        @NotBlank(message = "O titulo e obrigatorio")
        @Size(max = 150, message = "O titulo deve ter no maximo 150 caracteres")
        String title,

        @NotBlank(message = "A categoria e obrigatoria")
        @Size(max = 80, message = "A categoria deve ter no maximo 80 caracteres")
        String category,

        @NotNull(message = "O tipo de metrica e obrigatorio (HORAS ou QUESTOES)")
        MetricType metricType,

        @NotNull(message = "O valor alvo e obrigatorio")
        @Positive(message = "O valor alvo deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Valor alvo fora do limite permitido")
        BigDecimal targetValue,

        LocalDate deadline) {
}
