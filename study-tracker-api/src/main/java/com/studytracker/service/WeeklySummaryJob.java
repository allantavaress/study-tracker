package com.studytracker.service;

import com.studytracker.dto.response.RankingResponseDTO;
import com.studytracker.enums.RankingPeriod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Domingo a noite: resumo da semana para cada participante do ranking (aviso no app + push):
 * horas, comparacao com a semana anterior, posicao e quanto faltou para passar o da frente.
 */
@Component
public class WeeklySummaryJob {

    private static final Logger log = LoggerFactory.getLogger(WeeklySummaryJob.class);

    private final RankingService rankingService;
    private final NotificationService notificationService;
    private final Clock clock;

    public WeeklySummaryJob(RankingService rankingService, NotificationService notificationService, Clock clock) {
        this.rankingService = rankingService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.push.weekly-cron:0 0 20 * * SUN}", zone = "${app.zone}")
    public void sendWeeklySummaries() {
        LocalDate today = LocalDate.now(clock);
        RankingData data = rankingService.loadData();
        for (String[] summary : summaries(data, today)) {
            try {
                notificationService.notify(Long.valueOf(summary[0]), summary[1]);
            } catch (Exception e) {
                log.warn("Resumo semanal falhou para {}: {}", summary[0], e.toString());
            }
        }
    }

    /** [userId, mensagem] para quem estudou nesta semana ou na anterior. */
    static List<String[]> summaries(RankingData data, LocalDate today) {
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, today);
        LocalDate prevFrom = week.from().minusWeeks(1);
        LocalDate prevTo = week.to().minusWeeks(1);
        List<RankingResponseDTO.Entry> entries = RankingService.rank(data.rows(week.from(), week.to(), today), null);
        boolean dispute = RankingService.hasDispute(entries);

        return entries.stream()
                .filter(e -> e.minutes() > 0 || data.minutes(e.userId(), prevFrom, prevTo) > 0)
                .map(e -> new String[] {String.valueOf(e.userId()),
                        message(e, entries, data.minutes(e.userId(), prevFrom, prevTo), dispute)})
                .toList();
    }

    static String message(RankingResponseDTO.Entry me, List<RankingResponseDTO.Entry> entries, long previous, boolean dispute) {
        StringBuilder sb = new StringBuilder("📊 Sua semana: ")
                .append(RankingNotifier.formatMinutes(me.minutes())).append(" estudados");
        if (previous > 0) {
            long change = Math.round((me.minutes() - previous) * 100.0 / previous);
            sb.append(" (").append(change >= 0 ? "+" : "").append(change).append("% vs. a anterior)");
        }
        if (dispute && me.minutes() > 0) {
            sb.append(", ").append(me.position()).append("º lugar no ranking");
            entries.stream()
                    .filter(e -> e.minutes() > me.minutes())
                    .min((a, b) -> Long.compare(a.minutes(), b.minutes()))
                    .ifPresentOrElse(
                            ahead -> sb.append(". Faltou ").append(RankingNotifier.formatMinutes(ahead.minutes() - me.minutes()))
                                    .append(" para passar ").append(ahead.name().split("\\s+")[0]).append("."),
                            () -> sb.append(". Você terminou na frente! 👑"));
        } else {
            sb.append(me.minutes() == 0 ? ". Bora voltar na segunda! 💪" : ".");
        }
        return sb.toString();
    }
}
