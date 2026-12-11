package com.studytracker.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.response.TemporaryPasswordDTO;
import com.studytracker.service.AdminUserService;

import io.swagger.v3.oas.annotations.tags.Tag;

/** Contas (so admin): senha provisoria para quem esqueceu a sua. */
@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Usuários (admin)")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    @PostMapping("/{userId}/reset-password")
    public TemporaryPasswordDTO resetPassword(@PathVariable Long userId) {
        return service.resetPassword(userId);
    }
}
