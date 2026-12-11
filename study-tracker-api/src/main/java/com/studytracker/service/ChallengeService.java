package com.studytracker.service;

import com.studytracker.dto.request.ChallengeRequestDTO;
import com.studytracker.dto.response.ChallengesDTO;
import com.studytracker.entity.Challenge;
import com.studytracker.enums.ChallengeMetric;
import com.studytracker.enums.RankingPeriod;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.ChallengeRepository;
import com.studytracker.repository.RankingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Desafios da semana (ex.: "100 questões", "10h"): o admin cria, cada participante do ranking ve o seu
 * progresso e o dos outros, e recebe um aviso ao cumprir.
 */
@Service
public class ChallengeService {

    private final ChallengeRepository challenges;
    private final RankingRepository rankingRepository;
    private final AdminService adminService;
    private final NotificationService notificationService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ChallengeService(ChallengeRepository challenges,
                            RankingRepository rankingRepository,
                            AdminService adminService,
                            NotificationService notificationService,
                            CurrentUserProvider currentUser,
                            Clock clock) {
        this.challenges = challenges;
        this.rankingRepository = rankingRepository;
        this.adminService = adminService;
        this.notificationService = notificationService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    private RankingPeriodCalculator.Range currentWeek() {
        return RankingPeriodCalculator.range(RankingPeriod.WEEK, LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public ChallengesDTO getCurrent() {
        RankingPeriodCalculator.Range week = currentWeek();
        return build(challenges.findByWeekStartOrderByIdAsc(week.from()), week, currentUser.getUserId());
    }

    /** Para o admin: os da semana atual e os ja agendados para a proxima. */
    @Transactional(readOnly = true)
    public List<ChallengesDTO> getForAdmin() {
        adminService.requireAdmin();
        RankingPeriodCalculator.Range week = currentWeek();
        RankingPeriodCalculator.Range next = new RankingPeriodCalculator.Range(week.from().plusWeeks(1), week.to().plusWeeks(1));
        Long me = currentUser.getUserId();
        return List.of(build(challenges.findByWeekStartOrderByIdAsc(week.from()), week, me),
                build(challenges.findByWeekStartOrderByIdAsc(next.from()), next, me));
    }

    @Transactional
    public List<ChallengesDTO> create(ChallengeRequestDTO dto) {
        adminService.requireAdmin();
        LocalDate monday = currentWeek().from();
        Challenge challenge = new Challenge();
        challenge.setTitle(dto.title().trim());
        challenge.setMetric(dto.metric());
        challenge.setTarget(dto.target());
        challenge.setWeekStart(Boolean.TRUE.equals(dto.nextWeek()) ? monday.plusWeeks(1) : monday);
        challenge.setCreatedAt(LocalDateTime.now(clock));
        challenges.saveAndFlush(challenge);
        return getForAdmin();
    }

    @Transactional
    public List<ChallengesDTO> delete(Long id) {
        adminService.requireAdmin();
        Challenge challenge = challenges.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Desafio não encontrado"));
        challenges.delete(challenge);
        challenges.flush();
        return getForAdmin();
    }

    /** Chamado no registro de estudo (ja salvo): avisa quem acabou de cumprir um desafio da semana. */
    public void onStudyLogged(Long userId, LocalDate studyDate, int minutes, int questions) {
        RankingPeriodCalculator.Range week = currentWeek();
        if (studyDate.isBefore(week.from()) || studyDate.isAfter(week.to())) return;
        List<Challenge> list = challenges.findByWeekStartOrderByIdAsc(week.from());
        if (list.isEmpty()) return;
        boolean participant = rankingRepository.findParticipants(RankingRepository.SYSTEM_ACCOUNT_EMAIL).stream()
                .anyMatch(p -> p.getUserId().equals(userId));
        if (!participant) return;

        ChallengeRepository.UserTotals totals = challenges.totalsBetween(week.from(), week.to()).stream()
                .filter(t -> t.getUserId().equals(userId)).findFirst().orElse(null);
        long minutesAfter = totals == null ? 0 : totals.getMinutes();
        long questionsAfter = totals == null ? 0 : totals.getQuestions();
        for (Challenge c : list) {
            long after = c.getMetric() == ChallengeMetric.MINUTES ? minutesAfter : questionsAfter;
            long before = after - (c.getMetric() == ChallengeMetric.MINUTES ? minutes : questions);
            if (before < c.getTarget() && after >= c.getTarget()) {
                notificationService.notify(userId, "🏅 Desafio da semana cumprido: %s! Seu selo já aparece no ranking."
                        .formatted(c.getTitle()));
            }
        }
    }

    private ChallengesDTO build(List<Challenge> list, RankingPeriodCalculator.Range week, Long me) {
        if (list.isEmpty()) return new ChallengesDTO(week.from(), week.to(), List.of());
        Map<Long, ChallengeRepository.UserTotals> totals = new HashMap<>();
        challenges.totalsBetween(week.from(), week.to()).forEach(t -> totals.put(t.getUserId(), t));
        List<RankingRepository.Participant> participants =
                rankingRepository.findParticipants(RankingRepository.SYSTEM_ACCOUNT_EMAIL);

        List<ChallengesDTO.Item> items = list.stream().map(c -> {
            List<ChallengesDTO.Progress> progress = participants.stream()
                    .map(p -> {
                        long value = value(totals.get(p.getUserId()), c.getMetric());
                        return new ChallengesDTO.Progress(p.getUserId(), p.getName(), value,
                                value >= c.getTarget(), p.getUserId().equals(me));
                    })
                    .sorted(Comparator.comparingLong(ChallengesDTO.Progress::value).reversed()
                            .thenComparing(ChallengesDTO.Progress::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            long mine = value(totals.get(me), c.getMetric());
            int completed = (int) progress.stream().filter(ChallengesDTO.Progress::done).count();
            return new ChallengesDTO.Item(c.getId(), c.getTitle(), c.getMetric(), c.getTarget(), mine,
                    mine >= c.getTarget(), completed, progress);
        }).toList();
        return new ChallengesDTO(week.from(), week.to(), items);
    }

    private static long value(ChallengeRepository.UserTotals totals, ChallengeMetric metric) {
        if (totals == null) return 0;
        Long v = metric == ChallengeMetric.MINUTES ? totals.getMinutes() : totals.getQuestions();
        return v == null ? 0 : v;
    }
}
