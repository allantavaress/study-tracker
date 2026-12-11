package com.studytracker.service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.studytracker.entity.User;
import com.studytracker.exception.ApiException;
import com.studytracker.repository.UserRepository;

/**
 * Quem e administrador: os e-mails da variavel ADMIN_EMAILS (separados por virgula). Sem banco de papeis
 * de proposito: so o dono do servidor (quem configura o Render) consegue virar admin.
 */
@Service
public class AdminService {

    private final Set<String> adminEmails;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUser;

    public AdminService(@Value("${app.admin.emails:}") String adminEmails,
                        UserRepository userRepository,
                        CurrentUserProvider currentUser) {
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(AuthService::normalizeEmail)
                .filter(e -> !e.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    public boolean isAdmin(User user) {
        return user != null && adminEmails.contains(AuthService.normalizeEmail(user.getEmail()));
    }

    /** Lanca 403 se o usuario logado nao for admin. */
    public void requireAdmin() {
        User user = userRepository.findById(currentUser.getUserId()).orElse(null);
        if (!isAdmin(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Apenas o administrador pode fazer isso.");
        }
    }
}
