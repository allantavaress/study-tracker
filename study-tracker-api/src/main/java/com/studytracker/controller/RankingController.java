package com.studytracker.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.response.HallOfFameDTO;
import com.studytracker.dto.response.RankingResponseDTO;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.service.RankingService;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/ranking")
@Tag(name = "Ranking")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /** period invalido vira 400 pelo GlobalExceptionHandler (MethodArgumentTypeMismatchException). */
    @GetMapping
    public RankingResponseDTO ranking(@RequestParam(defaultValue = "WEEK") RankingPeriod period) {
        return rankingService.getRanking(period);
    }

    /** Semanas fechadas: quem terminou em 1o e em ultimo, e as contagens de cada um. */
    @GetMapping("/hall-of-fame")
    public HallOfFameDTO hallOfFame() {
        return rankingService.getHallOfFame();
    }
}
