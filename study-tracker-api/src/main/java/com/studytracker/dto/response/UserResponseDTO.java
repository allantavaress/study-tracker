package com.studytracker.dto.response;

import com.studytracker.entity.User;

/**
 * admin = pode gerenciar o ranking (participantes, titulos e senhas provisorias).
 * mustChangePassword = esta com senha provisoria e deve troca-la.
 */
public record UserResponseDTO(Long id, String name, String email, boolean admin, boolean mustChangePassword) {

    public static UserResponseDTO from(User user, boolean admin) {
        return new UserResponseDTO(user.getId(), user.getName(), user.getEmail(), admin, user.isMustChangePassword());
    }
}
