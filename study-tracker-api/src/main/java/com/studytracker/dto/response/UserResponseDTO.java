package com.studytracker.dto.response;

import com.studytracker.entity.User;

public record UserResponseDTO(Long id, String name, String email) {

    public static UserResponseDTO from(User user) {
        return new UserResponseDTO(user.getId(), user.getName(), user.getEmail());
    }
}
