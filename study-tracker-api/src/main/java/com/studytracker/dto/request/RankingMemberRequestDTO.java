package com.studytracker.dto.request;

import jakarta.validation.constraints.NotNull;

public record RankingMemberRequestDTO(@NotNull(message = "Informe se a pessoa participa do ranking") Boolean inRanking) {
}
