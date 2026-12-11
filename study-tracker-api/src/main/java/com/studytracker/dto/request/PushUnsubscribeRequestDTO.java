package com.studytracker.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PushUnsubscribeRequestDTO(@NotBlank @Size(max = 1000) String endpoint) {
}
