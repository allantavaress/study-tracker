package com.studytracker.controller;

import com.studytracker.dto.request.MockExamRequestDTO;
import com.studytracker.dto.response.MockExamDTO;
import com.studytracker.service.MockExamService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/mock-exams")
@Tag(name = "Simulados")
public class MockExamController {

    private final MockExamService service;

    public MockExamController(MockExamService service) {
        this.service = service;
    }

    @GetMapping
    public List<MockExamDTO> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MockExamDTO create(@Valid @RequestBody MockExamRequestDTO request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public MockExamDTO update(@PathVariable Long id, @Valid @RequestBody MockExamRequestDTO request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
