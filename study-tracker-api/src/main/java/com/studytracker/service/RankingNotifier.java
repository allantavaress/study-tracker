package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.studytracker.entity.RankingSettings;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.repository.RankingSettingsRepository;

/**
 * Depois de um registro de estudo: avisa quem foi ultrapassado no ranking da semana e, se for o caso,
 * que o grupo bateu a meta semanal. Chamado dentro da transacao do registro (o registro ja foi salvo).
 */
@Component
public class RankingNotifier {

    private final RankingService rankingService;
    private final RankingSettingsRepository settingsRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    public RankingNotifier(RankingService rankingService,
                           RankingSettingsRepository settingsRepository,
                           NotificationService notificationService,
                           Clock clock) {
        this.rankingService = rankingService;
        this.settingsRepository = settingsRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    public void onStudyLogged(Long authorId, LocalDate studyDate, int minutes) {
        LocalDate today = LocalDate.now(clock);
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, today);
        if (minutes <= 0 || studyDate.isBefore(week.from()) || studyDate.isAfter(week.to())) {
            return;
        }
        RankingData data = rankingService.loadData();
        if (!data.contains(authorId)) {
            return;
        }
        Map<Long, Long> after = new HashMap<>();
        data.userIds().forEach(id -> after.put(id, data.minutes(id, week.from(), week.to())));
        long authorAfter = after.get(authorId);
        long authorBefore = authorAfter - minutes;

        for (Map.Entry<Long, Long> other : after.entrySet()) {
            long theirs = other.getValue();
            if (!other.getKey().equals(authorId) && theirs > 0 && authorBefore < theirs && authorAfter > theirs) {
                notificationService.notify(other.getKey(), "%s te ultrapassou no ranking da semana! Agora está %s à sua frente."
                        .formatted(data.name(authorId), formatMinutes(authorAfter - theirs)));
            }
        }

        RankingSettings settings = settingsRepository.getSettings();
        Integer target = settings.getGroupWeeklyGoalMinutes();
        if (target != null && target > 0) {
            long total = after.values().stream().mapToLong(Long::longValue).sum();
            if (total - minutes < target && total >= target) {
                String message = "🎉 O grupo bateu a meta da semana: %s! O registro de %s fechou a conta."
                        .formatted(formatMinutes(target), data.name(authorId));
                data.userIds().forEach(id -> notificationService.notify(id, message));
            }
        }
    }

    static String formatMinutes(long minutes) {
        long h = minutes / 60;
        long m = minutes % 60;
        if (h == 0) return m + "min";
        return m == 0 ? h + "h" : h + "h " + m + "min";
    }
}
