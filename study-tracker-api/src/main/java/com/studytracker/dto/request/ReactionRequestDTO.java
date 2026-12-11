package com.studytracker.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReactionRequestDTO(
        @NotNull(message = "Escolha para quem é a reação")
        Long toUserId,
        @NotBlank(message = "Escolha a reação")
        @Size(max = 16, message = "Reação inválida")
        String emoji) {
}
