package com.studytracker.service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.studytracker.repository.RankingRepository;
import com.studytracker.service.RankingService.Row;

/**
 * Retrato do ranking em memoria: participantes e minutos por dia. Tudo que o ranking mostra (periodo,
 * ofensiva, setas, hall da fama, meta do grupo) e calculado daqui, sem novas consultas.
 */
public final class RankingData {

    private final Map<Long, String> participants;
    private final Map<Long, NavigableMap<LocalDate, Long>> daily;
    private final int minStreakMinutes;

    public RankingData(Collection<? extends RankingRepository.Participant> participants,
                       Collection<? extends RankingRepository.UserDay> days,
                       int minStreakMinutes) {
        this.participants = new LinkedHashMap<>();
        participants.forEach(p -> this.participants.put(p.getUserId(), p.getName()));
        this.daily = new HashMap<>();
        for (RankingRepository.UserDay d : days) {
            if (d.getMinutes() != null && this.participants.containsKey(d.getUserId())) {
                this.daily.computeIfAbsent(d.getUserId(), k -> new TreeMap<>()).merge(d.getStudyDate(), d.getMinutes(), Long::sum);
            }
        }
        this.minStreakMinutes = minStreakMinutes;
    }

    public Set<Long> userIds() {
        return participants.keySet();
    }

    public boolean contains(Long userId) {
        return participants.containsKey(userId);
    }

    public String name(Long userId) {
        return participants.get(userId);
    }

    /** Minutos no intervalo inclusivo; from/to nulos = sem limite. */
    public long minutes(Long userId, LocalDate from, LocalDate to) {
        NavigableMap<LocalDate, Long> days = daily.get(userId);
        if (days == null) return 0;
        NavigableMap<LocalDate, Long> slice = from == null && to == null ? days
                : from == null ? days.headMap(to, true)
                : to == null ? days.tailMap(from, true)
                : days.subMap(from, true, to, true);
        return slice.values().stream().mapToLong(Long::longValue).sum();
    }

    /** Ofensiva "viva" na data informada (mesma regra do dashboard: hoje ou ontem mantem). */
    public int streakAt(Long userId, LocalDate date) {
        NavigableMap<LocalDate, Long> days = daily.get(userId);
        if (days == null) return 0;
        Set<LocalDate> qualifying = days.headMap(date, true).entrySet().stream()
                .filter(e -> e.getValue() >= minStreakMinutes)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        return StreakCalculator.compute(qualifying, date).current();
    }

    /** Primeiro dia em que a pessoa estudou (null se nunca). */
    public LocalDate firstStudyDate(Long userId) {
        NavigableMap<LocalDate, Long> days = daily.get(userId);
        return days == null || days.isEmpty() ? null : days.firstKey();
    }

    public LocalDate firstStudyDate() {
        return daily.values().stream().filter(d -> !d.isEmpty()).map(NavigableMap::firstKey)
                .min(LocalDate::compareTo).orElse(null);
    }

    /** Linhas do placar de um intervalo, com a ofensiva medida em streakDate. */
    public List<Row> rows(Collection<Long> userIds, LocalDate from, LocalDate to, LocalDate streakDate) {
        return userIds.stream()
                .map(id -> new Row(id, name(id), minutes(id, from, to), streakAt(id, streakDate)))
                .toList();
    }

    public List<Row> rows(LocalDate from, LocalDate to, LocalDate streakDate) {
        return rows(participants.keySet(), from, to, streakDate);
    }

    /** Soma de todos os participantes no intervalo (meta do grupo). */
    public long totalMinutes(LocalDate from, LocalDate to) {
        return participants.keySet().stream().mapToLong(id -> minutes(id, from, to)).sum();
    }
}
