package com.studytracker.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.ChangePasswordRequestDTO;
import com.studytracker.dto.request.ForgotPasswordRequestDTO;
import com.studytracker.dto.request.ResetPasswordRequestDTO;
import com.studytracker.dto.request.LoginRequestDTO;
import com.studytracker.dto.request.RegisterRequestDTO;
import com.studytracker.dto.response.AuthConfigDTO;
import com.studytracker.dto.response.AuthResponseDTO;
import com.studytracker.dto.response.UserResponseDTO;
import com.studytracker.service.AuthService;
import com.studytracker.service.CurrentUserProvider;
import com.studytracker.service.PasswordResetService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final CurrentUserProvider currentUser;

    public AuthController(AuthService authService, PasswordResetService passwordResetService,
                          CurrentUserProvider currentUser) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.currentUser = currentUser;
    }

    @GetMapping("/config")
    public AuthConfigDTO config() {
        return new AuthConfigDTO(authService.isRegistrationEnabled(), passwordResetService.isEnabled());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponseDTO register(@Valid @RequestBody RegisterRequestDTO request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponseDTO login(@Valid @RequestBody LoginRequestDTO request, HttpServletRequest httpRequest) {
        // remoteAddr nao confia em X-Forwarded-For (que poderia ser forjado para escapar do bloqueio).
        // Atras de um proxy, vira efetivamente "por e-mail", o que continua protegendo contra forca bruta.
        String clientKey = httpRequest.getRemoteAddr() + "|" + AuthService.normalizeEmail(request.email());
        return authService.login(request, clientKey);
    }

    /** Sempre 204, tenha ou nao conta com o e-mail. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequestDTO request) {
        passwordResetService.requestReset(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequestDTO request, HttpServletRequest httpRequest) {
        passwordResetService.resetPassword(request.token(), request.newPassword(), httpRequest.getRemoteAddr());
    }

    @GetMapping("/me")
    public UserResponseDTO me() {
        return authService.me(currentUser.getUserId());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequestDTO request) {
        authService.changePassword(currentUser.getUserId(), request);
    }
}
