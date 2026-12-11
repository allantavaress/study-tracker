package com.studytracker.dto.response;

/** Senha provisoria gerada pelo admin: mostrada uma unica vez, nunca guardada em texto puro. */
public record TemporaryPasswordDTO(Long userId, String name, String email, String temporaryPassword) {
}
