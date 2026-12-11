package com.studytracker.service;

import com.studytracker.entity.PasswordResetToken;
import com.studytracker.entity.User;
import com.studytracker.exception.ApiException;
import com.studytracker.repository.PasswordResetTokenRepository;
import com.studytracker.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * "Esqueci minha senha": manda por e-mail um link que vale 30 minutos e uma unica vez.
 * A resposta nunca diz se o e-mail tem conta.
 */
@Service
public class PasswordResetService {

    static final Duration VALIDITY = Duration.ofMinutes(30);
    /** Um pedido por conta a cada 2 minutos (evita encher a caixa de alguem). */
    static final Duration COOLDOWN = Duration.ofMinutes(2);
    static final String INVALID_LINK = "Este link é inválido ou expirou. Peça um novo em \"Esqueci minha senha\".";

    private final PasswordResetTokenRepository tokens;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final LoginAttemptService loginAttemptService;
    private final Clock clock;
    private final String frontendUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(PasswordResetTokenRepository tokens,
                                UserRepository users,
                                PasswordEncoder passwordEncoder,
                                MailService mailService,
                                LoginAttemptService loginAttemptService,
                                Clock clock,
                                @Value("${app.frontend-url:}") String frontendUrl,
                                @Value("${app.cors.allowed-origins:http://localhost:5173}") String corsOrigins) {
        this.tokens = tokens;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.loginAttemptService = loginAttemptService;
        this.clock = clock;
        String url = frontendUrl == null || frontendUrl.isBlank() ? corsOrigins.split(",")[0].trim() : frontendUrl.trim();
        this.frontendUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public boolean isEnabled() {
        return mailService.isEnabled();
    }

    @Transactional
    public void requestReset(String rawEmail) {
        if (!isEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A recuperação por e-mail não está ativada. Peça ao admin uma senha provisória.");
        }
        User user = users.findByEmailIgnoreCase(AuthService.normalizeEmail(rawEmail)).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        if (user == null || tokens.existsByUserIdAndCreatedAtAfter(user.getId(), now.minus(COOLDOWN))) {
            return; // mesma resposta: nao revela se a conta existe
        }
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUserId(user.getId());
        entity.setTokenHash(sha256(token));
        entity.setCreatedAt(now);
        entity.setExpiresAt(now.plus(VALIDITY));
        tokens.save(entity);

        String link = frontendUrl + "/redefinir-senha?token=" + token;
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:480px;margin:auto;color:#262626">
                  <h2 style="color:#dd2a7b">📚 Study Tracker</h2>
                  <p>Oi, %s! Recebemos um pedido para criar uma nova senha.</p>
                  <p><a href="%s" style="display:inline-block;background:#0095f6;color:#fff;padding:12px 20px;
                     border-radius:8px;text-decoration:none;font-weight:bold">Criar nova senha</a></p>
                  <p style="font-size:13px;color:#737373">O link vale por 30 minutos e só pode ser usado uma vez.
                     Se não foi você, ignore este e-mail: sua senha continua a mesma.</p>
                </div>
                """.formatted(HtmlUtils.htmlEscape(user.getName().split("\\s+")[0]), link);
        String to = user.getEmail();
        runAfterCommit(() -> mailService.sendAsync(to, "Criar nova senha no Study Tracker", html));
    }

    @Transactional
    public void resetPassword(String token, String newPassword, String clientKey) {
        String attemptKey = "reset-password|" + clientKey;
        loginAttemptService.assertNotBlocked(attemptKey);
        LocalDateTime now = LocalDateTime.now(clock);
        PasswordResetToken entity = token == null ? null : tokens.findByTokenHash(sha256(token)).orElse(null);
        if (entity == null || entity.getUsedAt() != null || entity.getExpiresAt().isBefore(now)) {
            loginAttemptService.recordFailure(attemptKey);
            throw new ApiException(HttpStatus.BAD_REQUEST, INVALID_LINK);
        }
        User user = users.findById(entity.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, INVALID_LINK));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        users.save(user);
        tokens.invalidateAll(user.getId(), now);
        loginAttemptService.recordSuccess(attemptKey);
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
