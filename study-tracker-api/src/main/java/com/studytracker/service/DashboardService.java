package com.studytracker.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.dto.response.DashboardResponseDTO;
import com.studytracker.dto.response.GoalResponseDTO;
import com.studytracker.dto.response.StudyLogResponseDTO;
import com.studytracker.enums.GoalStatus;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.UserAchievementRepository;
import com.studytracker.repository.UserStatsRepository;

/** Consolida tudo que o dashboard precisa em uma unica chamada (RF04 / RNF01). */
@Service
public class DashboardService {

    private static final int RECENT_LOGS = 10;
    private static final int RECENT_ACHIEVEMENTS = 5;

    private final GoalRepository goalRepository;
    private final StudyLogRepository studyLogRepository;
    private final UserStatsRepository userStatsRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final GamificationService gamificationService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;
    private final int minStreakMinutes;

    public DashboardService(GoalRepository goalRepository,
                            StudyLogRepository studyLogRepository,
                            UserStatsRepository userStatsRepository,
                            UserAchievementRepository userAchievementRepository,
                            GamificationService gamificationService,
                            CurrentUserProvider currentUser,
                            Clock clock,
                            @Value("${app.streak.min-minutes:15}") int minStreakMinutes) {
        this.minStreakMinutes = minStreakMinutes;
        this.goalRepository = goalRepository;
        this.studyLogRepository = studyLogRepository;
        this.userStatsRepository = userStatsRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.gamificationService = gamificationService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO getDashboard() {
        Long userId = currentUser.getUserId();
        LocalDate today = LocalDate.now(clock);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);

        StreakCalculator.Snapshot streak = gamificationService.currentSnapshot(userId);
        int storedRecord = userStatsRepository.findById(userId).map(s -> s.getLongestStreak()).orElse(0);
        int longest = Math.max(storedRecord, streak.longest());

        List<GoalResponseDTO> activeGoals = goalRepository
                .findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, GoalStatus.EM_ANDAMENTO)
                .stream().map(GoalResponseDTO::from).toList();

        Pageable recentPage = PageRequest.of(0, RECENT_LOGS,
                Sort.by(Sort.Order.desc("studyDate"), Sort.Order.desc("id")));
        List<StudyLogResponseDTO> recentLogs = studyLogRepository.findByGoalUserId(userId, recentPage)
                .stream().map(StudyLogResponseDTO::from).toList();

        List<AchievementResponseDTO> recentAchievements = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDescIdDesc(userId, PageRequest.of(0, RECENT_ACHIEVEMENTS))
                .stream()
                .map(ua -> AchievementResponseDTO.unlocked(ua.getAchievement(), ua.getUnlockedAt()))
                .toList();

        // Ofensiva viva, mas o dia de hoje ainda nao conta: se nao estudar hoje, ela zera amanha.
        boolean streakAtRisk = streak.current() > 0 && streak.lastStudyDate() != null
                && streak.lastStudyDate().isBefore(today);

        return new DashboardResponseDTO(
                streak.current(),
                longest,
                streakAtRisk,
                minStreakMinutes,
                studyLogRepository.sumMinutesBetween(userId, today, today),
                studyLogRepository.sumMinutesBetween(userId, weekStart, weekEnd),
                studyLogRepository.sumQuestionsBetween(userId, today, today),
                studyLogRepository.sumQuestionsBetween(userId, weekStart, weekEnd),
                activeGoals,
                goalRepository.countByUserIdAndStatus(userId, GoalStatus.CONCLUIDA),
                recentLogs,
                recentAchievements);
    }
}
