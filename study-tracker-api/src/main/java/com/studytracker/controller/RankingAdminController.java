package com.studytracker.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.GroupGoalRequestDTO;
import com.studytracker.dto.request.RankingMemberRequestDTO;
import com.studytracker.dto.request.RankingTitlesRequestDTO;
import com.studytracker.dto.response.RankingAdminDTO;
import com.studytracker.service.RankingAdminService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Gestao do ranking: so o admin (ADMIN_EMAILS); os demais recebem 403. */
@RestController
@RequestMapping("/api/admin/ranking")
@Tag(name = "Ranking (admin)")
public class RankingAdminController {

    private final RankingAdminService service;

    public RankingAdminController(RankingAdminService service) {
        this.service = service;
    }

    @GetMapping
    public RankingAdminDTO get() {
        return service.get();
    }

    @PutMapping("/titles")
    public RankingAdminDTO setTitles(@Valid @RequestBody RankingTitlesRequestDTO request) {
        return service.setTitles(request);
    }

    @PutMapping("/group-goal")
    public RankingAdminDTO setGroupGoal(@Valid @RequestBody GroupGoalRequestDTO request) {
        return service.setGroupGoal(request.minutes());
    }

    @PutMapping("/members/{userId}")
    public RankingAdminDTO setMember(@PathVariable Long userId, @Valid @RequestBody RankingMemberRequestDTO request) {
        return service.setMember(userId, request.inRanking());
    }
}
