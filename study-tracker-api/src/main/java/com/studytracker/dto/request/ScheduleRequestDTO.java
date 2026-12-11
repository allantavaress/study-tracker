package com.studytracker.dto.request;

import java.util.List;

import com.studytracker.enums.ScheduleMode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cria ou substitui o cronograma. Para o SEQUENCIAL, a ordem da lista e a ordem da fila. */
public record ScheduleRequestDTO(
        @NotNull(message = "Escolha como seguir o cronograma")
        ScheduleMode mode,

        @NotEmpty(message = "Adicione pelo menos uma matéria")
        @Size(max = 50, message = "O cronograma pode ter no máximo 50 matérias")
        List<@Valid ScheduleItemRequestDTO> items) {
}
