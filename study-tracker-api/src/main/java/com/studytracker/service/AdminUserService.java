package com.studytracker.service;

import java.security.SecureRandom;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.TemporaryPasswordDTO;
import com.studytracker.entity.User;
import com.studytracker.exception.ApiException;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.RankingRepository;
import com.studytracker.repository.UserRepository;

/** Acoes do admin sobre contas de outras pessoas. */
@Service
public class AdminUserService {

    /** Sem caracteres faceis de confundir (0/O, 1/l/I) para ditar a senha a um amigo. */
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int TEMP_PASSWORD_LENGTH = 10;

    private final AdminService adminService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUser;
    private final SecureRandom random = new SecureRandom();

    public AdminUserService(AdminService adminService,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            CurrentUserProvider currentUser) {
        this.adminService = adminService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /**
     * Gera uma senha provisoria para quem esqueceu a sua. A pessoa entra com ela e o app pede para
     * troca-la. A propria conta do admin nao: para isso existe "Alterar senha".
     */
    @Transactional
    public TemporaryPasswordDTO resetPassword(Long userId) {
        adminService.requireAdmin();
        if (userId.equals(currentUser.getUserId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Para a sua própria conta, use Minha conta > Alterar senha.");
        }
        User user = userRepository.findById(userId)
                .filter(u -> !RankingRepository.SYSTEM_ACCOUNT_EMAIL.equalsIgnoreCase(u.getEmail()))
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        String password = generate();
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setMustChangePassword(true);
        userRepository.save(user);
        return new TemporaryPasswordDTO(user.getId(), user.getName(), user.getEmail(), password);
    }

    private String generate() {
        StringBuilder sb = new StringBuilder(TEMP_PASSWORD_LENGTH);
        for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
