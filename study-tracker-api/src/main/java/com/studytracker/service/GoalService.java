package com.studytracker.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.GoalRequestDTO;
import com.studytracker.dto.request.GoalUpdateRequestDTO;
import com.studytracker.dto.response.GoalResponseDTO;
import com.studytracker.entity.Goal;
import com.studytracker.enums.GoalStatus;
import com.studytracker.enums.MetricType;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.UserRepository;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final StudyLogRepository studyLogRepository;
    private final UserRepository userRepository;
    private final GamificationService gamificationService;
    private final CurrentUserProvider currentUser;

    public GoalService(GoalRepository goalRepository,
                       StudyLogRepository studyLogRepository,
                       UserRepository userRepository,
                       GamificationService gamificationService,
                       CurrentUserProvider currentUser) {
        this.goalRepository = goalRepository;
        this.studyLogRepository = studyLogRepository;
        this.userRepository = userRepository;
        this.gamificationService = gamificationService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<GoalResponseDTO> list(GoalStatus status) {
        Long userId = currentUser.getUserId();
        List<Goal> goals = status == null
                ? goalRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId)
                : goalRepository.findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, status);
        return goals.stream().map(GoalResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public GoalResponseDTO get(Long id) {
        return GoalResponseDTO.from(findOwned(id));
    }

    @Transactional
    public GoalResponseDTO create(GoalRequestDTO dto) {
        Goal goal = new Goal();
        goal.setUser(userRepository.getReferenceById(currentUser.getUserId()));
        goal.setTitle(dto.title().trim());
        goal.setCategory(dto.category().trim());
        goal.setMetricType(dto.metricType());
        goal.setTargetValue(dto.targetValue());
        goal.setCurrentValue(BigDecimal.ZERO);
        goal.setDeadline(dto.deadline());
        goal.setStatus(GoalStatus.EM_ANDAMENTO);
        return GoalResponseDTO.from(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponseDTO update(Long id, GoalUpdateRequestDTO dto) {
        Goal goal = findOwned(id);
        boolean targetChanged = goal.getTargetValue().compareTo(dto.targetValue()) != 0;

        goal.setTitle(dto.title().trim());
        if (dto.category() != null && !dto.category().isBlank()) {
            goal.setCategory(dto.category().trim());
        }
        goal.setTargetValue(dto.targetValue());
        goal.setDeadline(dto.deadline());

        // Mudou o alvo: a meta pode passar a estar concluida (ou deixar de estar).
        if (targetChanged) {
            boolean completedNow = recalculateProgress(goal, true);
            if (completedNow) {
                gamificationService.checkAndUnlock(currentUser.getUserId());
            }
        }
        return GoalResponseDTO.from(goalRepository.save(goal));
    }

    /** Altera o status manualmente (concluir, pausar, retomar). */
    @Transactional
    public GoalResponseDTO updateStatus(Long id, GoalStatus status) {
        Goal goal = findOwned(id);
        goal.setStatus(status);
        goalRepository.save(goal);
        if (status == GoalStatus.CONCLUIDA) {
            gamificationService.checkAndUnlock(currentUser.getUserId());
        }
        return GoalResponseDTO.from(goal);
    }

    /** Exclui a meta e (via ON DELETE CASCADE) seus registros; as estatisticas sao recalculadas. */
    @Transactional
    public void delete(Long id) {
        Goal goal = findOwned(id);
        goalRepository.delete(goal);
        goalRepository.flush();
        gamificationService.recalculateStats(currentUser.getUserId());
    }

    public Goal findOwned(Long id) {
        return goalRepository.findByIdAndUserId(id, currentUser.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Meta não encontrada: " + id));
    }

    /**
     * Regra 3: recalcula o valor acumulado SEMPRE a partir da soma dos registros no banco.
     * Ao atingir 100% a meta vira CONCLUIDA.
     *
     * @param allowReopen se true, uma meta CONCLUIDA que caiu abaixo de 100% (exclusao/edicao de registro,
     *                    aumento do alvo) volta para EM_ANDAMENTO.
     * @return true se a meta acabou de ser concluida por este recalculo
     */
    public boolean recalculateProgress(Goal goal, boolean allowReopen) {
        long minutes = 0;
        long questions = 0;
        if (goal.getMetricType() == MetricType.HORAS) {
            minutes = studyLogRepository.sumMinutesByGoalId(goal.getId());
        } else {
            questions = studyLogRepository.sumQuestionsByGoalId(goal.getId());
        }

        BigDecimal current = ProgressCalculator.currentValue(goal.getMetricType(), minutes, questions);
        goal.setCurrentValue(current);

        boolean complete = ProgressCalculator.isComplete(current, goal.getTargetValue());
        if (complete && goal.getStatus() != GoalStatus.CONCLUIDA) {
            goal.setStatus(GoalStatus.CONCLUIDA);
            return true;
        }
        if (!complete && allowReopen && goal.getStatus() == GoalStatus.CONCLUIDA) {
            goal.setStatus(GoalStatus.EM_ANDAMENTO);
        }
        return false;
    }
}
