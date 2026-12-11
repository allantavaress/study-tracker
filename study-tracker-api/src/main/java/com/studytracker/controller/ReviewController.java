package com.studytracker.controller;

import com.studytracker.dto.response.ReviewsDTO;
import com.studytracker.service.ReviewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
@Tag(name = "Revisão espaçada")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ReviewsDTO list() {
        return reviewService.list();
    }

    /** Agenda revisoes em 1, 7 e 30 dias para um registro de estudo. */
    @PostMapping("/from-log/{studyLogId}")
    public ReviewsDTO schedule(@PathVariable Long studyLogId) {
        return reviewService.scheduleFor(studyLogId);
    }

    @PostMapping("/{id}/done")
    public ReviewsDTO done(@PathVariable Long id) {
        return reviewService.markDone(id);
    }
}
