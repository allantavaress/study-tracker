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

    static int level(long minutes, int minStreakMinutes) {
        if (minutes <= 0) return 0;
        if (minutes < minStreakMinutes) return 1;
        if (minutes <= 60) return 2;
        if (minutes <= 120) return 3;
        return 4;
    }
}
