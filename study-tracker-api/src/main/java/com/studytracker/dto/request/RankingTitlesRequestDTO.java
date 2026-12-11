package com.studytracker.dto.request;

import jakarta.validation.constraints.Size;

/** Titulos do ranking; vazio ou nulo = sem titulo. */
public record RankingTitlesRequestDTO(
        @Size(max = 40, message = "O título do 1º lugar pode ter no máximo 40 caracteres") String firstTitle,
        @Size(max = 40, message = "O título do último lugar pode ter no máximo 40 caracteres") String lastTitle) {
}
