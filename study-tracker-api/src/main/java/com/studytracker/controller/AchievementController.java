package com.studytracker.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.service.CurrentUserProvider;
import com.studytracker.service.GamificationService;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/achievements")
@Tag(name = "Conquistas")
public class AchievementController {

    private final GamificationService gamificationService;
    private final CurrentUserProvider currentUser;

    public AchievementController(GamificationService gamificationService, CurrentUserProvider currentUser) {
        this.gamificationService = gamificationService;
        this.currentUser = currentUser;
    }

    /** Catalogo completo, indicando quais conquistas ja foram desbloqueadas. */
    @GetMapping
    public List<AchievementResponseDTO> list() {
        return gamificationService.listAchievements(currentUser.getUserId());
    }
}
