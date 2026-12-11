package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.StudyLogRequestDTO;
import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.dto.response.PageResponseDTO;
import com.studytracker.dto.response.StudyLogCreatedResponseDTO;
import com.studytracker.dto.response.StudyLogResponseDTO;
import com.studytracker.entity.Goal;
import com.studytracker.entity.StudyLog;
import com.studytracker.exception.BusinessException;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.StudyLogRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

@Service
public class StudyLogService {

    private final StudyLogRepository studyLogRepository;
    private final GoalService goalService;
    private final GamificationService gamificationService;
    private final ScheduleService scheduleService;
    private final RankingNotifier rankingNotifier;
    private final ChallengeService challengeService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public StudyLogService(StudyLogRepository studyLogRepository,
                           GoalService goalService,
                           GamificationService gamificationService,
                           ScheduleService scheduleService,
                           RankingNotifier rankingNotifier,
                           ChallengeService challengeService,
                           CurrentUserProvider currentUser,
                           Clock clock) {
        this.studyLogRepository = studyLogRepository;
        this.goalService = goalService;
        this.gamificationService = gamificationService;
        this.scheduleService = scheduleService;
        this.rankingNotifier = rankingNotifier;
        this.challengeService = challengeService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * Fluxo B: persiste o registro, recalcula a meta, atualiza ofensiva, verifica conquistas e
     * devolve a mensagem de incentivo, tudo em uma unica transacao.
     */
    @Transactional
    public StudyLogCreatedResponseDTO create(StudyLogRequestDTO dto) {
        Long userId = currentUser.getUserId();
        Goal goal = goalService.findOwned(dto.goalId());
        validate(dto);

        int streakBefore = gamificationService.currentStreak(userId);

        StudyLog log = new StudyLog();
        apply(log, goal, dto);
        log = studyLogRepository.save(log);

        boolean goalCompleted = goalService.recalculateProgress(goal, false);
        int streakAfter = gamificationService.recalculateStats(userId).getCurrentStreak();
        List<AchievementResponseDTO> newAchievements = gamificationService.checkAndUnlock(userId);

        boolean streakIncreased = streakAfter > streakBefore;
        double percentage = ProgressCalculator.percentage(goal.getCurrentValue(), goal.getTargetValue());
        String message = GamificationService.buildEncouragementMessage(
                goal.getMetricType(),
                log.getDurationMinutes(),
                log.getQuestionsDone(),
                goal.getTitle(),
                percentage,
                goalCompleted,
                streakIncreased,
                streakAfter,
                newAchievements.size());
        // Ranking: avisa quem foi ultrapassado e se o grupo bateu a meta da semana
        rankingNotifier.onStudyLogged(userId, log.getStudyDate(), log.getDurationMinutes());
        challengeService.onStudyLogged(userId, log.getStudyDate(), log.getDurationMinutes(),
                log.getQuestionsDone() == null ? 0 : log.getQuestionsDone());
        // Cronograma sequencial: estudou a materia da vez, a fila anda.
        String nextSubject = scheduleService.onStudyLogged(userId, goal).orElse(null);
        if (nextSubject != null) {
            message = message + " Próxima matéria do cronograma: " + nextSubject + ".";
        }

        return new StudyLogCreatedResponseDTO(
                StudyLogResponseDTO.from(log),
                percentage,
                goal.getCurrentValue(),
                goal.getStatus(),
                goalCompleted,
                streakIncreased,
                streakAfter,
                message,
                newAchievements);
    }

    @Transactional
    public StudyLogResponseDTO update(Long id, StudyLogRequestDTO dto) {
        Long userId = currentUser.getUserId();
        StudyLog log = findOwned(id);
        Goal oldGoal = log.getGoal();
        Goal newGoal = goalService.findOwned(dto.goalId());
        validate(dto);

        apply(log, newGoal, dto);
        studyLogRepository.saveAndFlush(log);

        goalService.recalculateProgress(newGoal, true);
        if (!oldGoal.getId().equals(newGoal.getId())) {
            goalService.recalculateProgress(oldGoal, true);
        }
        gamificationService.recalculateStats(userId);
        gamificationService.checkAndUnlock(userId);
        return StudyLogResponseDTO.from(log);
    }

    /** Remove o registro e recalcula (via SUM) o progresso da meta e a ofensiva. */
    @Transactional
    public void delete(Long id) {
        StudyLog log = findOwned(id);
        Goal goal = log.getGoal();
        studyLogRepository.delete(log);
        studyLogRepository.flush();

        goalService.recalculateProgress(goal, true);
        gamificationService.recalculateStats(currentUser.getUserId());
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<StudyLogResponseDTO> list(Long goalId, String category,
                                                     LocalDate startDate, LocalDate endDate,
                                                     Pageable pageable) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final");
        }
        Long userId = currentUser.getUserId();

        Specification<StudyLog> spec = (root, query, cb) -> {
            Join<StudyLog, Goal> goal = root.join("goal");
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(goal.get("user").get("id"), userId));
            if (goalId != null) {
                predicates.add(cb.equal(goal.get("id"), goalId));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(goal.get("category")), category.trim().toLowerCase()));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("studyDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("studyDate"), endDate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<StudyLog> page = studyLogRepository.findAll(spec, pageable);
        return PageResponseDTO.from(page, StudyLogResponseDTO::from);
    }

    private StudyLog findOwned(Long id) {
        StudyLog log = studyLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de estudo não encontrado: " + id));
        // Garante que o registro pertence a uma meta do usuario corrente.
        goalService.findOwned(log.getGoal().getId());
        return log;
    }

    private void validate(StudyLogRequestDTO dto) {
        if (dto.studyDate().isAfter(LocalDate.now(clock))) {
            throw new BusinessException("A data do estudo não pode ser futura");
        }
        int done = dto.questionsDone() == null ? 0 : dto.questionsDone();
        int right = dto.questionsRight() == null ? 0 : dto.questionsRight();
        if (right > done) {
            throw new BusinessException("Questões acertadas não podem exceder as questões resolvidas");
        }
    }

    private void apply(StudyLog log, Goal goal, StudyLogRequestDTO dto) {
        log.setGoal(goal);
        log.setStudyDate(dto.studyDate());
        log.setDurationMinutes(dto.durationMinutes());
        log.setQuestionsDone(dto.questionsDone() == null ? 0 : dto.questionsDone());
        log.setQuestionsRight(dto.questionsRight() == null ? 0 : dto.questionsRight());
        log.setTopic(dto.topic().trim());
        log.setNotes(dto.notes() == null || dto.notes().isBlank() ? null : dto.notes().trim());
    }
}
