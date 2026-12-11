package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.HeatmapDTO;
import com.studytracker.dto.response.StatsOverviewDTO;
import com.studytracker.exception.BusinessException;
import com.studytracker.repository.StudyLogRepository;

@Service
public class StatsService {

    static final int MAX_DAYS = 731;

    private final StudyLogRepository studyLogRepository;
    private final CurrentUserProvider currentUser;
    private final Clock clock;
    private final int minStreakMinutes;

    public StatsService(StudyLogRepository studyLogRepository,
                        CurrentUserProvider currentUser,
                        Clock clock,
                        @Value("${app.streak.min-minutes:15}") int minStreakMinutes) {
        this.studyLogRepository = studyLogRepository;
        this.currentUser = currentUser;
        this.clock = clock;
        this.minStreakMinutes = minStreakMinutes;
    }

    /** Ultimos {@code days} dias, terminando hoje. */
    @Transactional(readOnly = true)
    public HeatmapDTO heatmap(int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new BusinessException("O período deve ter entre 1 e " + MAX_DAYS + " dias");
        }
        LocalDate end = LocalDate.now(clock);
        LocalDate start = end.minusDays(days - 1L);

        Map<LocalDate, StudyLogRepository.DailyTotals> byDate = studyLogRepository
                .findDailyTotalsBetween(currentUser.getUserId(), start, end).stream()
                .collect(Collectors.toMap(StudyLogRepository.DailyTotals::getStudyDate, Function.identity()));

        List<HeatmapDTO.Day> result = new ArrayList<>(days);
        int activeDays = 0;
        long totalMinutes = 0;
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            StudyLogRepository.DailyTotals totals = byDate.get(date);
            long minutes = totals == null || totals.getMinutes() == null ? 0 : totals.getMinutes();
            long questions = totals == null || totals.getQuestions() == null ? 0 : totals.getQuestions();
            if (minutes > 0) {
                activeDays++;
                totalMinutes += minutes;
            }
            result.add(new HeatmapDTO.Day(date, minutes, questions, level(minutes, minStreakMinutes),
                    minutes >= minStreakMinutes));
        }
        return new HeatmapDTO(start, end, minStreakMinutes, activeDays, totalMinutes, result);
    }

    static final int MAX_WEEKS = 52;

    /** Ultimas {@code weeks} semanas (segunda a domingo), terminando na semana atual. */
    @Transactional(readOnly = true)
    public StatsOverviewDTO overview(int weeks) {
        if (weeks < 1 || weeks > MAX_WEEKS) {
            throw new BusinessException("O período deve ter entre 1 e " + MAX_WEEKS + " semanas");
        }
        LocalDate today = LocalDate.now(clock);
        LocalDate thisMonday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate start = thisMonday.minusWeeks(weeks - 1L);
        LocalDate end = thisMonday.plusDays(6);

        long[][] perWeek = new long[weeks][3]; // minutos, questoes, acertos
        Map<String, long[]> perCategory = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (var log : studyLogRepository.findByGoalUserIdAndStudyDateBetween(currentUser.getUserId(), start, end)) {
            int index = (int) java.time.temporal.ChronoUnit.WEEKS.between(start, log.getStudyDate());
            long minutes = log.getDurationMinutes();
            long questions = log.getQuestionsDone() == null ? 0 : log.getQuestionsDone();
            long right = log.getQuestionsRight() == null ? 0 : log.getQuestionsRight();
            perWeek[index][0] += minutes;
            perWeek[index][1] += questions;
            perWeek[index][2] += right;
            long[] cat = perCategory.computeIfAbsent(log.getGoal().getCategory().trim(), k -> new long[2]);
            cat[0] += minutes;
            cat[1] += questions;
        }

        List<StatsOverviewDTO.Week> weekList = new ArrayList<>(weeks);
        long totalMinutes = 0, totalQuestions = 0, totalRight = 0;
        for (int i = 0; i < weeks; i++) {
            long[] w = perWeek[i];
            weekList.add(new StatsOverviewDTO.Week(start.plusWeeks(i), w[0], w[1], w[2], accuracy(w[2], w[1])));
            totalMinutes += w[0];
            totalQuestions += w[1];
            totalRight += w[2];
        }
        List<StatsOverviewDTO.Category> categories = perCategory.entrySet().stream()
                .map(e -> new StatsOverviewDTO.Category(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(java.util.Comparator.comparingLong(StatsOverviewDTO.Category::minutes).reversed())
                .toList();
        return new StatsOverviewDTO(start, end, weekList, categories, totalMinutes, totalQuestions, totalRight,
                accuracy(totalRight, totalQuestions));
    }

    /** Percentual com uma casa; null sem questoes. */
    static Double accuracy(long right, long questions) {
        return questions <= 0 ? null : Math.round(Math.min(right, questions) * 1000.0 / questions) / 10.0;
    }

    static int level(long minutes, int minStreakMinutes) {
        if (minutes <= 0) return 0;
        if (minutes < minStreakMinutes) return 1;
        if (minutes <= 60) return 2;
        if (minutes <= 120) return 3;
        return 4;
    }
}
