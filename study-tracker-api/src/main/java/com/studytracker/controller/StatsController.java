package com.studytracker.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.response.HeatmapDTO;
import com.studytracker.dto.response.StatsOverviewDTO;
import com.studytracker.service.StatsService;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/stats")
@Tag(name = "Estatísticas")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/heatmap")
    public HeatmapDTO heatmap(@RequestParam(defaultValue = "365") int days) {
        return statsService.heatmap(days);
    }

    @GetMapping("/overview")
    public StatsOverviewDTO overview(@RequestParam(defaultValue = "12") int weeks) {
        return statsService.overview(weeks);
    }
}
