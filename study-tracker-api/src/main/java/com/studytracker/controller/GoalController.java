package com.studytracker.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.GoalRequestDTO;
import com.studytracker.dto.request.GoalStatusRequestDTO;
import com.studytracker.dto.request.GoalUpdateRequestDTO;
import com.studytracker.dto.response.GoalResponseDTO;
import com.studytracker.enums.GoalStatus;
import com.studytracker.service.GoalService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/goals")
@Tag(name = "Metas")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalResponseDTO> list(@RequestParam(required = false) GoalStatus status) {
        return goalService.list(status);
    }

    @GetMapping("/{id}")
    public GoalResponseDTO get(@PathVariable Long id) {
        return goalService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponseDTO create(@Valid @RequestBody GoalRequestDTO request) {
        return goalService.create(request);
    }

    @PutMapping("/{id}")
    public GoalResponseDTO update(@PathVariable Long id, @Valid @RequestBody GoalUpdateRequestDTO request) {
        return goalService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public GoalResponseDTO updateStatus(@PathVariable Long id, @Valid @RequestBody GoalStatusRequestDTO request) {
        return goalService.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        goalService.delete(id);
    }
}
