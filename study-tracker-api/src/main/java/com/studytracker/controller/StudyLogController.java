package com.studytracker.controller;

import java.time.LocalDate;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.StudyLogRequestDTO;
import com.studytracker.dto.response.PageResponseDTO;
import com.studytracker.dto.response.StudyLogCreatedResponseDTO;
import com.studytracker.dto.response.StudyLogResponseDTO;
import com.studytracker.service.StudyLogService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/study-logs")
@Tag(name = "Registros de estudo")
public class StudyLogController {

    private static final int MAX_PAGE_SIZE = 100;

    private final StudyLogService studyLogService;

    public StudyLogController(StudyLogService studyLogService) {
        this.studyLogService = studyLogService;
    }

    @GetMapping
    public PageResponseDTO<StudyLogResponseDTO> list(
            @RequestParam(required = false) Long goalId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("studyDate"), Sort.Order.desc("id")));
        return studyLogService.list(goalId, category, startDate, endDate, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudyLogCreatedResponseDTO create(@Valid @RequestBody StudyLogRequestDTO request) {
        return studyLogService.create(request);
    }

    @PutMapping("/{id}")
    public StudyLogResponseDTO update(@PathVariable Long id, @Valid @RequestBody StudyLogRequestDTO request) {
        return studyLogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        studyLogService.delete(id);
    }
}
