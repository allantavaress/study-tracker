package com.studytracker.service;

import com.studytracker.dto.response.HallOfFameDTO;
import com.studytracker.dto.response.ProfileDTO;
import com.studytracker.dto.response.RankingResponseDTO;
import com.studytracker.entity.RankingSettings;
import com.studytracker.entity.UserStats;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.RankingSettingsRepository;
import com.studytracker.repository.UserAchievementRepository;
import com.studytracker.repository.UserStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Perfil publico (dentro do grupo) de quem participa do ranking. */
@Service
public class ProfileService {

    private final RankingService rankingService;
    private final RankingSettingsRepository settingsRepository;
    private final UserStatsRepository userStatsRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final ReactionService reactionService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ProfileService(RankingService rankingService,
                          RankingSettingsRepository settingsRepository,
                          UserStatsRepository userStatsRepository,
                          UserAchievementRepository userAchievementRepository,
                          ReactionService reactionService,
                          CurrentUserProvider currentUser,
                          Clock clock) {
        this.rankingService = rankingService;
        this.settingsRepository = settingsRepository;
        this.userStatsRepository = userStatsRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.reactionService = reactionService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProfileDTO get(Long userId) {
        RankingData data = rankingService.loadData();
        if (!data.contains(userId)) {
            throw new ResourceNotFoundException("Essa pessoa não está no ranking");
        }
        Long me = currentUser.getUserId();
        LocalDate today = LocalDate.now(clock);
        RankingPeriodCalculator.Range week = RankingPeriodCalculator.range(RankingPeriod.WEEK, today);
        RankingPeriodCalculator.Range month = RankingPeriodCalculator.range(RankingPeriod.MONTH, today);
        RankingSettings settings = settingsRepository.getSettings();

        List<RankingResponseDTO.Entry> weekEntries = RankingService.withTitles(
                RankingService.rank(data.rows(week.from(), week.to(), today), me),
                settings.getFirstTitle(), settings.getLastTitle());
        RankingResponseDTO.Entry mine = weekEntries.stream().filter(e -> e.userId().equals(userId)).findFirst().orElse(null);

        HallOfFameDTO hall = RankingService.hallOfFame(data, today, me, settings.getFirstTitle(), settings.getLastTitle());
        HallOfFameDTO.Standing standing = hall.standings().stream()
                .filter(s -> s.userId().equals(userId)).findFirst().orElse(null);

        int currentStreak = data.streakAt(userId, today);
        int longest = Math.max(currentStreak, userStatsRepository.findById(userId).map(UserStats::getLongestStreak).orElse(0));

        List<ProfileDTO.Badge> badges = userAchievementRepository.findByUserIdOrderByUnlockedAtDescIdDesc(userId).stream()
                .map(ua -> new ProfileDTO.Badge(ua.getAchievement().getCode(), ua.getAchievement().getTitle(),
                        ua.getAchievement().getDescription(), ua.getAchievement().getIcon(), ua.getUnlockedAt()))
                .toList();

        var reactions = reactionService.getWeek().items().stream()
                .filter(i -> i.userId().equals(userId)).findFirst()
                .map(i -> i.counts()).orElse(java.util.Map.of());

        return new ProfileDTO(
                userId,
                data.name(userId),
                userId.equals(me),
                currentStreak,
                longest,
                mine == null ? null : mine.position(),
                weekEntries.size(),
                data.minutes(userId, week.from(), week.to()),
                data.minutes(userId, month.from(), month.to()),
                data.minutes(userId, null, null),
                standing == null ? 0 : standing.firsts(),
                standing == null ? 0 : standing.lasts(),
                standing == null ? 0 : standing.firstStreak(),
                settings.getFirstTitle(),
                settings.getLastTitle(),
                mine == null ? null : mine.title(),
                reactions,
                badges);
    }
}
