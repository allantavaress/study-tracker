package com.studytracker.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDTO(
        @NotBlank(message = "O e-mail é obrigatório")
        @Size(max = 150, message = "E-mail inválido")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        @Size(max = 72, message = "Senha inválida")
        String password) {
}
