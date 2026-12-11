package com.studytracker.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Reacoes recebidas por cada participante na semana atual. mine: as que o usuario logado ja deu hoje
 * (tocar de novo tira).
 */
public record ReactionsDTO(LocalDate from, LocalDate to, List<String> emojis, List<Item> items) {

    public record Item(Long userId, Map<String, Long> counts, List<String> mine) {
    }
}
