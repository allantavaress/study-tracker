package com.studytracker.service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.TreeSet;

/**
 * Regra de negocio 2: ofensiva (streak).
 * <p>
 * Recebe os dias em que o usuario atingiu o minimo de estudo e calcula:
 * <ul>
 *   <li>current: dias consecutivos terminando hoje ou ontem (ontem ainda mantem a ofensiva viva
 *       ate o fim de hoje);</li>
 *   <li>longest: maior sequencia consecutiva do historico informado;</li>
 *   <li>lastStudyDate: ultimo dia qualificado.</li>
 * </ul>
 * Calcular a partir dos dias (e nao incrementar um contador) mantem a ofensiva correta
 * mesmo com registros retroativos, edicoes e exclusoes.
 */
public final class StreakCalculator {

    public record Snapshot(int current, int longest, LocalDate lastStudyDate) {
        public static final Snapshot EMPTY = new Snapshot(0, 0, null);
    }

    private StreakCalculator() {
    }

    public static Snapshot compute(Collection<LocalDate> qualifyingDays, LocalDate today) {
        if (qualifyingDays == null || qualifyingDays.isEmpty()) {
            return Snapshot.EMPTY;
        }

        TreeSet<LocalDate> days = new TreeSet<>(qualifyingDays);
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            run = (previous != null && previous.plusDays(1).equals(day)) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }

        LocalDate last = days.last();
        // 'run' agora e o tamanho da sequencia que termina em 'last'.
        boolean alive = !last.isBefore(today.minusDays(1));
        int current = alive ? run : 0;
        return new Snapshot(current, longest, last);
    }
}
