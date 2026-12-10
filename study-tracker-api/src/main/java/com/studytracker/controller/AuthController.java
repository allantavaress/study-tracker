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
import com.studytracker.dto.request.LoginRequestDTO;
import com.studytracker.dto.request.RegisterRequestDTO;
import com.studytracker.dto.response.AuthConfigDTO;
import com.studytracker.dto.response.AuthResponseDTO;
import com.studytracker.dto.response.UserResponseDTO;
import com.studytracker.service.AuthService;
import com.studytracker.service.CurrentUserProvider;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserProvider currentUser;

    public AuthController(AuthService authService, CurrentUserProvider currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @GetMapping("/config")
    public AuthConfigDTO config() {
        return new AuthConfigDTO(authService.isRegistrationEnabled());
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
