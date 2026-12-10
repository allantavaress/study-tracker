package com.studytracker.dto.request;

import com.studytracker.enums.GoalStatus;

import jakarta.validation.constraints.NotNull;

public record GoalStatusRequestDTO(
        @NotNull(message = "O status é obrigatório") GoalStatus status) {
}
