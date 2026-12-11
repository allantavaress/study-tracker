package com.studytracker.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.ScheduleRequestDTO;
import com.studytracker.dto.response.ScheduleResponseDTO;
import com.studytracker.service.ScheduleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schedule")
@Tag(name = "Cronograma")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping
    @Operation(summary = "Cronograma do usuário (204 se ele não criou um)")
    public ResponseEntity<ScheduleResponseDTO> get() {
        return scheduleService.get().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Operation(summary = "Cria ou substitui o cronograma")
    public ScheduleResponseDTO save(@Valid @RequestBody ScheduleRequestDTO request) {
        return scheduleService.save(request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete() {
        scheduleService.delete();
    }

    @PostMapping("/advance")
    @Operation(summary = "Sequencial: conclui ou pula a matéria da vez")
    public ScheduleResponseDTO advance() {
        return scheduleService.advance();
    }

    @PostMapping("/back")
    @Operation(summary = "Sequencial: volta para a matéria anterior")
    public ScheduleResponseDTO back() {
        return scheduleService.back();
    }
}
