package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.studytracker.dto.response.ScheduleResponseDTO;
import com.studytracker.repository.PushSubscriptionRepository;
import com.studytracker.repository.ReviewRepository;
import com.studytracker.repository.StudyLogRepository;

/**
 * Lembretes por push para quem ativou as notificacoes (chegam com o site fechado):
 * de manha, a materia do dia no cronograma; a noite, a ofensiva que acaba hoje se ainda nao estudou.
 * O servidor precisa estar acordado (o workflow "Manter a API acordada" cuida disso).
 */
@Component
public class PushReminderJob {

    private static final Logger log = LoggerFactory.getLogger(PushReminderJob.class);

    private final PushSubscriptionRepository subscriptions;
    private final ScheduleService scheduleService;
    private final StudyLogRepository studyLogRepository;
    private final GamificationService gamificationService;
    private final PushService pushService;
    private final ReviewRepository reviewRepository;
    private final Clock clock;
    private final int minStreakMinutes;

    public PushReminderJob(PushSubscriptionRepository subscriptions,
                           ScheduleService scheduleService,
                           StudyLogRepository studyLogRepository,
                           GamificationService gamificationService,
                           PushService pushService,
                           ReviewRepository reviewRepository,
                           Clock clock,
                           @Value("${app.streak.min-minutes:15}") int minStreakMinutes) {
        this.subscriptions = subscriptions;
        this.scheduleService = scheduleService;
        this.studyLogRepository = studyLogRepository;
        this.gamificationService = gamificationService;
        this.pushService = pushService;
        this.reviewRepository = reviewRepository;
        this.clock = clock;
        this.minStreakMinutes = minStreakMinutes;
    }

    @Scheduled(cron = "${app.push.schedule-cron:0 0 8 * * *}", zone = "${app.zone}")
    public void scheduleOfTheDay() {
        for (Long userId : subscriptions.findSubscribedUserIds()) {
            try {
                scheduleService.getFor(userId).map(PushReminderJob::scheduleMessage)
                        .ifPresent(message -> pushService.sendNow(userId, message));
            } catch (Exception e) {
                log.warn("Lembrete do cronograma falhou para {}: {}", userId, e.toString());
            }
            try {
                long due = reviewRepository.countByUserIdAndDoneAtIsNullAndDueDateLessThanEqual(userId, LocalDate.now(clock));
                if (due > 0) {
                    pushService.sendNow(userId, "🔁 Você tem %d %s para hoje. Revisar fixa o conteúdo!"
                            .formatted(due, due == 1 ? "revisão" : "revisões"));
                }
            } catch (Exception e) {
                log.warn("Lembrete de revisões falhou para {}: {}", userId, e.toString());
            }
        }
    }

    @Scheduled(cron = "${app.push.streak-cron:0 0 20 * * *}", zone = "${app.zone}")
    public void streakAtRisk() {
        LocalDate today = LocalDate.now(clock);
        for (Long userId : subscriptions.findSubscribedUserIds()) {
            try {
                int streak = gamificationService.currentStreak(userId);
                long todayMinutes = studyLogRepository.findDailyMinutes(userId).stream()
                        .filter(d -> today.equals(d.getStudyDate()))
                        .mapToLong(d -> d.getMinutes() == null ? 0 : d.getMinutes())
                        .sum();
                if (streak > 0 && todayMinutes < minStreakMinutes) {
                    pushService.sendNow(userId, "🔥 Sua ofensiva de %d %s acaba hoje! Estude pelo menos %d min para manter."
                            .formatted(streak, streak == 1 ? "dia" : "dias", minStreakMinutes));
                }
            } catch (Exception e) {
                log.warn("Lembrete da ofensiva falhou para {}: {}", userId, e.toString());
            }
        }
    }

    /** "📅 Hoje é dia de estudar Matemática e Física." (nulo se nao ha nada pendente hoje) */
    static String scheduleMessage(ScheduleResponseDTO schedule) {
        List<String> pending = schedule.todayItems().stream()
                .filter(e -> !e.done())
                .map(ScheduleResponseDTO.Entry::subject)
                .distinct()
                .toList();
        if (pending.isEmpty()) return null;
        String subjects = pending.size() == 1 ? pending.get(0)
                : String.join(", ", pending.subList(0, pending.size() - 1)) + " e " + pending.get(pending.size() - 1);
        return schedule.mode().name().equals("SEQUENCIAL")
                ? "📅 Matéria da vez no seu cronograma: " + subjects + "."
                : "📅 Hoje é dia de estudar " + subjects + ".";
    }
}
