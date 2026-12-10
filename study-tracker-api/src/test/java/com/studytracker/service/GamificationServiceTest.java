package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.entity.Achievement;
import com.studytracker.entity.User;
import com.studytracker.entity.UserAchievement;
import com.studytracker.entity.UserStats;
import com.studytracker.enums.MetricType;
import com.studytracker.repository.AchievementRepository;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.StudyLogRepository.DailyMinutes;
import com.studytracker.repository.UserAchievementRepository;
import com.studytracker.repository.UserRepository;
import com.studytracker.repository.UserStatsRepository;

@ExtendWith(MockitoExtension.class)
class GamificationServiceTest {

    private static final Long USER_ID = 1L;
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Mock StudyLogRepository studyLogRepository;
    @Mock UserStatsRepository userStatsRepository;
    @Mock UserRepository userRepository;
    @Mock GoalRepository goalRepository;
    @Mock AchievementRepository achievementRepository;
    @Mock UserAchievementRepository userAchievementRepository;

    private GamificationService service;

    /** Hoje = 2026-12-10, 10:00 em Sao Paulo. */
    private Clock clockAt(String isoLocalDateTime) {
        Instant instant = java.time.LocalDateTime.parse(isoLocalDateTime).atZone(ZONE).toInstant();
        return Clock.fixed(instant, ZONE);
    }

    @BeforeEach
    void setUp() {
        service = new GamificationService(studyLogRepository, userStatsRepository, userRepository, goalRepository,
                achievementRepository, userAchievementRepository, clockAt("2026-12-10T10:00:00"), 15);
    }

    private static DailyMinutes day(String date, long minutes) {
        LocalDate studyDate = LocalDate.parse(date);
        return new DailyMinutes() {
            @Override
            public LocalDate getStudyDate() {
                return studyDate;
            }

            @Override
            public Long getMinutes() {
                return minutes;
            }
        };
    }

    // ---------------------------------------------------------------- ofensiva

    @Test
    void streakIgnoresDaysBelowMinimumMinutes() {
        when(studyLogRepository.findDailyMinutes(USER_ID)).thenReturn(List.of(
                day("2026-12-10", 14),   // abaixo de 15 min: nao conta
                day("2026-12-09", 30),
                day("2026-12-08", 15))); // exatamente o minimo: conta

        var snapshot = service.currentSnapshot(USER_ID);

        // Hoje nao qualifica, mas ontem sim: a ofensiva continua viva com 2 dias.
        assertThat(snapshot.current()).isEqualTo(2);
        assertThat(snapshot.lastStudyDate()).isEqualTo(LocalDate.parse("2026-12-09"));
    }

    @Test
    void recalculateStatsKeepsHistoricRecordWhenCurrentStreakIsLower() {
        UserStats stats = new UserStats(USER_ID);
        stats.setLongestStreak(12);
        when(userStatsRepository.findById(USER_ID)).thenReturn(java.util.Optional.of(stats));
        when(userStatsRepository.save(any(UserStats.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studyLogRepository.findDailyMinutes(USER_ID)).thenReturn(List.of(day("2026-12-10", 60)));
        when(studyLogRepository.sumMinutesByUserId(USER_ID)).thenReturn(60L);

        UserStats result = service.recalculateStats(USER_ID);

        assertThat(result.getCurrentStreak()).isEqualTo(1);
        assertThat(result.getLongestStreak()).isEqualTo(12);
        assertThat(result.getTotalMinutes()).isEqualTo(60);
    }

    // -------------------------------------------------------------- conquistas

    @Test
    void checkAndUnlockUnlocksOnlyEarnedAndNotYetOwnedAchievements() {
        UserStats stats = new UserStats(USER_ID);
        stats.setLongestStreak(7);
        stats.setTotalMinutes(30);
        when(userStatsRepository.findById(USER_ID)).thenReturn(java.util.Optional.of(stats));

        Achievement firstStep = achievement(1L, "FIRST_STEP");
        Achievement streak5 = achievement(2L, "STREAK_5");
        Achievement streak7 = achievement(3L, "STREAK_7");
        Achievement focus10 = achievement(4L, "FOCUS_10H");
        when(achievementRepository.findAllByOrderByIdAsc()).thenReturn(List.of(firstStep, streak5, streak7, focus10));

        UserAchievement owned = new UserAchievement();
        owned.setAchievement(firstStep); // ja desbloqueada antes
        when(userAchievementRepository.findByUserIdOrderByUnlockedAtDescIdDesc(USER_ID)).thenReturn(List.of(owned));

        when(studyLogRepository.sumQuestionsByUserId(USER_ID)).thenReturn(0L);
        when(studyLogRepository.countByGoalUserId(USER_ID)).thenReturn(3L);
        when(goalRepository.countByUserIdAndStatus(any(), any())).thenReturn(0L);
        when(userRepository.getReferenceById(USER_ID)).thenReturn(new User());
        when(userAchievementRepository.save(any(UserAchievement.class))).thenAnswer(inv -> {
            UserAchievement ua = inv.getArgument(0);
            ua.setUnlockedAt(java.time.LocalDateTime.now());
            return ua;
        });

        List<AchievementResponseDTO> unlocked = service.checkAndUnlock(USER_ID);

        // 7 dias seguidos desbloqueia STREAK_5 e STREAK_7; FIRST_STEP ja existia; 30 min nao chega a 10h.
        assertThat(unlocked).extracting(AchievementResponseDTO::code).containsExactly("STREAK_5", "STREAK_7");
    }

    @Test
    void achievementThresholds() {
        var none = new GamificationService.Metrics(0, 0, 0, 0, 0);
        assertThat(GamificationService.isEarned("FIRST_STEP", none)).isFalse();
        assertThat(GamificationService.isEarned("FIRST_STEP", new GamificationService.Metrics(0, 0, 0, 1, 0))).isTrue();
        assertThat(GamificationService.isEarned("FOCUS_10H", new GamificationService.Metrics(0, 599, 0, 1, 0))).isFalse();
        assertThat(GamificationService.isEarned("FOCUS_10H", new GamificationService.Metrics(0, 600, 0, 1, 0))).isTrue();
        assertThat(GamificationService.isEarned("QUESTIONS_100", new GamificationService.Metrics(0, 0, 100, 1, 0))).isTrue();
        assertThat(GamificationService.isEarned("FIRST_GOAL_DONE", new GamificationService.Metrics(0, 0, 0, 1, 1))).isTrue();
        assertThat(GamificationService.isEarned("CODIGO_DESCONHECIDO", new GamificationService.Metrics(99, 99999, 999, 99, 9))).isFalse();
    }

    // ---------------------------------------------------------------- mensagens

    @Test
    void messageMatchesSpecExample() {
        String message = GamificationService.buildEncouragementMessage(
                MetricType.HORAS, 60, 0, "Dominar Spring Boot", 45.0, false, false, 1, 0);

        assertThat(message).isEqualTo("Mais 1h registrada! Você já completou 45% da meta 'Dominar Spring Boot'.");
    }

    @Test
    void messageForQuestionGoalsMentionsQuestions() {
        String message = GamificationService.buildEncouragementMessage(
                MetricType.QUESTOES, 40, 25, "Direito Constitucional", 12.5, false, false, 1, 0);

        assertThat(message).startsWith("Mais 25 questões resolvidas!").contains("12%");
    }

    @Test
    void messageCelebratesCompletionStreakAndAchievements() {
        String message = GamificationService.buildEncouragementMessage(
                MetricType.HORAS, 90, 0, "Java", 100.0, true, true, 4, 2);

        assertThat(message)
                .startsWith("Mais 1h30 registradas!")
                .contains("concluiu a meta 'Java'")
                .contains("Ofensiva de 4 dias")
                .contains("2 novas conquistas")
                .doesNotContain("completou");
    }

    @Test
    void durationPhraseFormatting() {
        assertThat(GamificationService.durationPhrase(45)).isEqualTo("45min registrados!");
        assertThat(GamificationService.durationPhrase(60)).isEqualTo("1h registrada!");
        assertThat(GamificationService.durationPhrase(120)).isEqualTo("2h registradas!");
        assertThat(GamificationService.durationPhrase(125)).isEqualTo("2h05 registradas!");
    }

    private static Achievement achievement(Long id, String code) {
        Achievement a = new Achievement();
        a.setId(id);
        a.setCode(code);
        a.setTitle(code);
        a.setDescription(code);
        a.setIcon("x");
        return a;
    }
}
