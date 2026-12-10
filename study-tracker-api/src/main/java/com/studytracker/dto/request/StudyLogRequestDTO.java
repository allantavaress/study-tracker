package com.studytracker.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record StudyLogRequestDTO(
        @NotNull(message = "A meta e obrigatoria")
        Long goalId,

        @NotNull(message = "A data do estudo e obrigatoria")
        LocalDate studyDate,

        @NotNull(message = "A duracao em minutos e obrigatoria")
        @Positive(message = "A duracao deve ser maior que zero")
        Integer durationMinutes,

        @PositiveOrZero(message = "A quantidade de questoes nao pode ser negativa")
        Integer questionsDone,

        @PositiveOrZero(message = "A quantidade de acertos nao pode ser negativa")
        Integer questionsRight,

        @NotBlank(message = "O topico e obrigatorio")
        @Size(max = 150, message = "O topico deve ter no maximo 150 caracteres")
        String topic,

        @Size(max = 5000, message = "As anotacoes devem ter no maximo 5000 caracteres")
        String notes) {
}
