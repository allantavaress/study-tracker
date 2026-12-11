package com.studytracker.dto.request;

import jakarta.validation.constraints.NotNull;

/** Marca como lidos todos os avisos ate este id (inclusive). */
public record MarkNotificationsReadDTO(@NotNull(message = "Informe até qual aviso marcar como lido") Long upToId) {
}
