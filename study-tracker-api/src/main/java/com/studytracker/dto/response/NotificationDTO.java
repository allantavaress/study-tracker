package com.studytracker.dto.response;

import java.time.LocalDateTime;

import com.studytracker.entity.Notification;

public record NotificationDTO(Long id, String message, LocalDateTime createdAt) {

    public static NotificationDTO from(Notification n) {
        return new NotificationDTO(n.getId(), n.getMessage(), n.getCreatedAt());
    }
}
