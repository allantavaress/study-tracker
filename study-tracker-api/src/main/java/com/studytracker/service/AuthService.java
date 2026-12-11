package com.studytracker.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.ChangePasswordRequestDTO;
import com.studytracker.dto.request.LoginRequestDTO;
import com.studytracker.dto.request.RegisterRequestDTO;
import com.studytracker.dto.response.AuthResponseDTO;
import com.studytracker.dto.response.UserResponseDTO;
import com.studytracker.entity.User;
import com.studytracker.entity.UserStats;
import com.studytracker.exception.ApiException;
import com.studytracker.repository.UserRepository;
import com.studytracker.repository.UserStatsRepository;

@Service
public class AuthService {

    static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos";

    private final UserRepository userRepository;
    private final UserStatsRepository userStatsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final AdminService adminService;
    private final boolean registrationEnabled;
    /** Hash ficticio: o login gasta o mesmo tempo exista ou nao o e-mail (evita descobrir contas pelo tempo). */
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       UserStatsRepository userStatsRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       LoginAttemptService loginAttemptService,
                       AdminService adminService,
                       @Value("${app.registration.enabled}") boolean registrationEnabled) {
        this.userRepository = userRepository;
        this.userStatsRepository = userStatsRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
        this.adminService = adminService;
        this.registrationEnabled = registrationEnabled;
        this.dummyHash = passwordEncoder.encode("timing-protection-placeholder");
    }

    public boolean isRegistrationEnabled() {
        return registrationEnabled;
    }

    /** Cria a conta e ja devolve o token (o usuario entra direto apos o cadastro). */
    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO dto) {
        if (!registrationEnabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "O cadastro de novas contas está desativado.");
        }
        String email = normalizeEmail(dto.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }

        User user = new User();
        user.setName(dto.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(dto.password()));
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Cadastro simultaneo com o mesmo e-mail
            throw new ApiException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }
        userStatsRepository.save(new UserStats(user.getId()));

        return toAuthResponse(user);
    }

    /**
     * @param clientKey identifica quem tenta entrar (IP + e-mail) para o bloqueio por excesso de tentativas
     */
    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO dto, String clientKey) {
        loginAttemptService.assertNotBlocked(clientKey);

        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(dto.email())).orElse(null);
        String hash = (user != null && user.getPasswordHash() != null) ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(dto.password(), hash);

        if (user == null || user.getPasswordHash() == null || !matches) {
            loginAttemptService.recordFailure(clientKey);
            throw new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
        loginAttemptService.recordSuccess(clientKey);
        return toAuthResponse(user);
    }

    /**
     * Troca a senha do usuario logado, conferindo a atual. Erros de senha atual contam para o mesmo
     * bloqueio por excesso de tentativas do login (um token roubado nao serve para descobrir a senha).
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequestDTO dto) {
        String attemptKey = "change-password|" + userId;
        loginAttemptService.assertNotBlocked(attemptKey);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sessão inválida. Entre novamente."));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(dto.currentPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(attemptKey);
            // 400 (e nao 401) para o frontend nao confundir com sessao expirada
            throw new ApiException(HttpStatus.BAD_REQUEST, "A senha atual está incorreta.");
        }
        if (dto.currentPassword().equals(dto.newPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A nova senha deve ser diferente da atual.");
        }
        loginAttemptService.recordSuccess(attemptKey);
        user.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO me(Long userId) {
        return userRepository.findById(userId)
                .map(user -> UserResponseDTO.from(user, adminService.isAdmin(user)))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sessão inválida. Entre novamente."));
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponseDTO toAuthResponse(User user) {
        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponseDTO(token.value(), "Bearer", token.expiresAt(),
                UserResponseDTO.from(user, adminService.isAdmin(user)));
    }
}
