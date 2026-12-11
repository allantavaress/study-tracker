package com.studytracker.dto.response;

import com.studytracker.entity.User;

/** admin = pode gerenciar o ranking (participantes e titulos). */
public record UserResponseDTO(Long id, String name, String email, boolean admin) {

    public static UserResponseDTO from(User user, boolean admin) {
        return new UserResponseDTO(user.getId(), user.getName(), user.getEmail(), admin);
    }
}
