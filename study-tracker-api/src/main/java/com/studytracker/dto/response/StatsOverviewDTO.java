package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;

/**
 * Graficos do Historico: semanas (segunda a domingo) com horas e questoes, minutos por categoria
 * de meta no mesmo intervalo e o acerto geral. accuracy e null quando nao houve questoes.
 */
public record StatsOverviewDTO(LocalDate from,
                               LocalDate to,
                               List<Week> weeks,
                               List<Category> categories,
                               long totalMinutes,
                               long totalQuestions,
                               long totalRight,
                               Double accuracy) {

    public record Week(LocalDate from, long minutes, long questions, long right, Double accuracy) {
    }

    public record Category(String category, long minutes, long questions) {
    }
}
