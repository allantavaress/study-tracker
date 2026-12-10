package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.entity.Achievement;
import com.studytracker.entity.UserAchievement;
import com.studytracker.entity.UserStats;
import com.studytracker.enums.GoalStatus;
import com.studytracker.enums.MetricType;
import com.studytracker.repository.AchievementRepository;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.UserAchievementRepository;
import com.studytracker.repository.UserRepository;
import com.studytracker.repository.UserStatsRepository;

/**
 * Motor de gamificacao: ofensiva (streak), conquistas e mensagens de incentivo.
 */
@Service
public class GamificationService {

    private final StudyLogRepository studyLogRepository;
    private final UserStatsRepository userStatsRepository;
    private final UserRepository userRepository;
    private final GoalRepository goalRepository;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final Clock clock;
    private final int minStreakMinutes;

    public GamificationService(StudyLogRepository studyLogRepository,
                               UserStatsRepository userStatsRepository,
                               UserRepository userRepository,
                               GoalRepository goalRepository,
                               AchievementRepository achievementRepository,
                               UserAchievementRepository userAchievementRepository,
                               Clock clock,
                               @Value("${app.streak.min-minutes:15}") int minStreakMinutes) {
        this.studyLogRepository = studyLogRepository;
        this.userStatsRepository = userStatsRepository;
        this.userRepository = userRepository;
        this.goalRepository = goalRepository;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.clock = clock;
        this.minStreakMinutes = minStreakMinutes;
    }

    // ------------------------------------------------------------------ Ofensiva

    /** Ofensiva efetiva "agora", calculada a partir dos registros (sem gravar nada). */
    @Transactional(readOnly = true)
    public StreakCalculator.Snapshot currentSnapshot(Long userId) {
        Set<LocalDate> qualifyingDays = studyLogRepository.findDailyMinutes(userId).stream()
                .filter(d -> d.getMinutes() != null && d.getMinutes() >= minStreakMinutes)
                .map(StudyLogRepository.DailyMinutes::getStudyDate)
                .collect(Collectors.toSet());
        return StreakCalculator.compute(qualifyingDays, LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public int currentStreak(Long userId) {
        return currentSnapshot(userId).current();
    }

    /**
     * Recalcula e persiste user_stats a partir dos registros do banco.
     * O recorde (longestStreak) nunca diminui, mesmo se um registro for excluido.
     */
    @Transactional
    public UserStats recalculateStats(Long userId) {
        StreakCalculator.Snapshot snapshot = currentSnapshot(userId);
        UserStats stats = userStatsRepository.findById(userId).orElseGet(() -> new UserStats(userId));
        stats.setCurrentStreak(snapshot.current());
        stats.setLongestStreak(Math.max(stats.getLongestStreak(), snapshot.longest()));
        stats.setLastStudyDate(snapshot.lastStudyDate());
        stats.setTotalMinutes(studyLogRepository.sumMinutesByUserId(userId));
        return userStatsRepository.save(stats);
    }

    // ---------------------------------------------------------------- Conquistas

    /** Verifica os marcos e desbloqueia (uma unica vez) as conquistas ainda nao obtidas. */
    @Transactional
    public List<AchievementResponseDTO> checkAndUnlock(Long userId) {
        UserStats stats = userStatsRepository.findById(userId).orElseGet(() -> recalculateStats(userId));
        Set<String> alreadyUnlocked = userAchievementRepository.findByUserIdOrderByUnlockedAtDescIdDesc(userId)
                .stream()
                .map(ua -> ua.getAchievement().getCode())
                .collect(Collectors.toSet());

        Metrics metrics = new Metrics(
                stats.getLongestStreak(),
                stats.getTotalMinutes(),
                studyLogRepository.sumQuestionsByUserId(userId),
                studyLogRepository.countByGoalUserId(userId),
                goalRepository.countByUserIdAndStatus(userId, GoalStatus.CONCLUIDA));

        List<AchievementResponseDTO> newlyUnlocked = new ArrayList<>();
        for (Achievement achievement : achievementRepository.findAllByOrderByIdAsc()) {
            if (alreadyUnlocked.contains(achievement.getCode()) || !isEarned(achievement.getCode(), metrics)) {
                continue;
            }
            UserAchievement unlocked = new UserAchievement();
            unlocked.setUser(userRepository.getReferenceById(userId));
            unlocked.setAchievement(achievement);
            unlocked = userAchievementRepository.save(unlocked);
            newlyUnlocked.add(AchievementResponseDTO.unlocked(achievement, unlocked.getUnlockedAt()));
        }
        return newlyUnlocked;
    }

    /** Catalogo completo de conquistas, marcando quais ja foram desbloqueadas. */
    @Transactional(readOnly = true)
    public List<AchievementResponseDTO> listAchievements(Long userId) {
        Map<String, UserAchievement> unlockedByCode = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDescIdDesc(userId).stream()
                .collect(Collectors.toMap(ua -> ua.getAchievement().getCode(), ua -> ua));

        return achievementRepository.findAllByOrderByIdAsc().stream()
                .map(a -> {
                    UserAchievement ua = unlockedByCode.get(a.getCode());
                    return ua == null
                            ? AchievementResponseDTO.locked(a)
                            : AchievementResponseDTO.unlocked(a, ua.getUnlockedAt());
                })
                .toList();
    }

    /** Dados necessarios para avaliar os marcos. */
    record Metrics(int longestStreak, long totalMinutes, long totalQuestions, long totalLogs, long completedGoals) {
    }

    static boolean isEarned(String code, Metrics m) {
        return switch (code) {
            case "FIRST_STEP" -> m.totalLogs() >= 1;
            case "STREAK_5" -> m.longestStreak() >= 5;
            case "STREAK_7" -> m.longestStreak() >= 7;
            case "STREAK_30" -> m.longestStreak() >= 30;
            case "FOCUS_10H" -> m.totalMinutes() >= 10 * 60;
            case "FOCUS_100H" -> m.totalMinutes() >= 100 * 60;
            case "QUESTIONS_100" -> m.totalQuestions() >= 100;
            case "FIRST_GOAL_DONE" -> m.completedGoals() >= 1;
            default -> false;
        };
    }

    // ------------------------------------------------------- Mensagens de incentivo

    /**
     * Mensagem contextualizada apos cada registro, ex.:
     * "Mais 1h registrada! Voce ja completou 45% da meta 'Dominar Spring Boot'."
     */
    public static String buildEncouragementMessage(MetricType metricType,
                                                   int durationMinutes,
                                                   int questionsDone,
                                                   String goalTitle,
                                                   double progressPercentage,
                                                   boolean goalCompleted,
                                                   boolean streakIncreased,
                                                   int currentStreak,
                                                   int newAchievements) {
        StringBuilder message = new StringBuilder();

        if (metricType == MetricType.QUESTOES && questionsDone > 0) {
            message.append(questionsDone == 1
                    ? "Mais 1 questão resolvida!"
                    : "Mais " + questionsDone + " questões resolvidas!");
        } else {
            message.append("Mais ").append(durationPhrase(durationMinutes));
        }

        if (goalCompleted) {
            message.append(" Parabéns, você concluiu a meta '").append(goalTitle).append("'! 🎉");
        } else {
            int percent = (int) Math.floor(progressPercentage);
            message.append(" Você já completou ").append(percent)
                    .append("% da meta '").append(goalTitle).append("'.");
        }

        if (streakIncreased && currentStreak > 1) {
            message.append(" Ofensiva de ").append(currentStreak).append(" dias! 🔥");
        }
        if (newAchievements > 0) {
            message.append(newAchievements == 1
                    ? " Você desbloqueou uma nova conquista!"
                    : " Você desbloqueou " + newAchievements + " novas conquistas!");
        }
        return message.toString();
    }

    static String durationPhrase(int minutes) {
        if (minutes < 60) {
            return minutes + "min registrados!";
        }
        int hours = minutes / 60;
        int rest = minutes % 60;
        if (rest == 0) {
            return hours == 1 ? "1h registrada!" : hours + "h registradas!";
        }
        return hours + "h" + String.format("%02d", rest) + " registradas!";
    }
}
