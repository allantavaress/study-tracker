package com.studytracker.dto.response;

/** Configuracao publica usada pelas telas de login/cadastro. */
public record AuthConfigDTO(boolean registrationEnabled, boolean passwordResetEnabled) {
}
