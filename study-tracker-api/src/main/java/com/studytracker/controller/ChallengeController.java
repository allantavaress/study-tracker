package com.studytracker.controller;

import com.studytracker.dto.request.ChallengeRequestDTO;
import com.studytracker.dto.response.ChallengesDTO;
import com.studytracker.service.ChallengeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Desafios da semana")
public class ChallengeController {

    private final ChallengeService challengeService;

    public ChallengeController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping("/api/challenges")
    public ChallengesDTO current() {
        return challengeService.getCurrent();
    }

    /** [semana atual, proxima semana] */
    @GetMapping("/api/admin/challenges")
    public List<ChallengesDTO> admin() {
        return challengeService.getForAdmin();
    }

    @PostMapping("/api/admin/challenges")
    public List<ChallengesDTO> create(@Valid @RequestBody ChallengeRequestDTO request) {
        return challengeService.create(request);
    }

    @DeleteMapping("/api/admin/challenges/{id}")
    public List<ChallengesDTO> delete(@PathVariable Long id) {
        return challengeService.delete(id);
    }
}
