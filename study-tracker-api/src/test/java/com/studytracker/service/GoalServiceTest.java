package com.studytracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.studytracker.dto.request.GoalUpdateRequestDTO;
import com.studytracker.entity.Goal;
import com.studytracker.enums.GoalStatus;
import com.studytracker.enums.MetricType;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    private static final Long USER_ID = 1L;

    @Mock GoalRepository goalRepository;
    @Mock StudyLogRepository studyLogRepository;
    @Mock UserRepository userRepository;
    @Mock GamificationService gamificationService;
    @Mock CurrentUserProvider currentUser;

    private GoalService service;

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.getUserId()).thenReturn(USER_ID);
        service = new GoalService(goalRepository, studyLogRepository, userRepository, gamificationService,
                currentUser);
    }

    private static Goal goal(MetricType type, String target, GoalStatus status) {
        Goal g = new Goal();
        g.setId(10L);
        g.setTitle("Meta");
        g.setCategory("Programacao");
        g.setMetricType(type);
        g.setTargetValue(new BigDecimal(target));
        g.setStatus(status);
        return g;
    }

    // ------------------------------------------------------- progresso por metrica

    @Test
    void hoursGoalIsComputedFromSumOfMinutesDividedBy60() {
        Goal goal = goal(MetricType.HORAS, "30", GoalStatus.EM_ANDAMENTO);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(750L); // 12,5 h

        boolean completed = service.recalculateProgress(goal, false);

        assertThat(completed).isFalse();
        assertThat(goal.getCurrentValue()).isEqualByComparingTo("12.50");
        assertThat(ProgressCalculator.percentage(goal.getCurrentValue(), goal.getTargetValue())).isEqualTo(41.67);
        assertThat(goal.getStatus()).isEqualTo(GoalStatus.EM_ANDAMENTO);
    }

    @Test
    void questionsGoalIgnoresMinutesAndSumsQuestions() {
        Goal goal = goal(MetricType.QUESTOES, "200", GoalStatus.EM_ANDAMENTO);
        when(studyLogRepository.sumQuestionsByGoalId(10L)).thenReturn(50L);

        service.recalculateProgress(goal, false);

        assertThat(goal.getCurrentValue()).isEqualByComparingTo("50");
        assertThat(ProgressCalculator.percentage(goal.getCurrentValue(), goal.getTargetValue())).isEqualTo(25.0);
        verify(studyLogRepository, never()).sumMinutesByGoalId(any());
    }

    @Test
    void reachingTheTargetCompletesTheGoalAndCapsAt100() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.EM_ANDAMENTO);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(720L); // 12 h > 10 h

        boolean completed = service.recalculateProgress(goal, false);

        assertThat(completed).isTrue();
        assertThat(goal.getStatus()).isEqualTo(GoalStatus.CONCLUIDA);
        assertThat(ProgressCalculator.percentage(goal.getCurrentValue(), goal.getTargetValue())).isEqualTo(100.0);
    }

    @Test
    void alreadyCompletedGoalDoesNotReportCompletionAgain() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.CONCLUIDA);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(900L);

        assertThat(service.recalculateProgress(goal, false)).isFalse();
        assertThat(goal.getStatus()).isEqualTo(GoalStatus.CONCLUIDA);
    }

    @Test
    void deletingALogReopensACompletedGoalThatFellBelowTarget() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.CONCLUIDA);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(300L); // 5 h

        service.recalculateProgress(goal, true);

        assertThat(goal.getStatus()).isEqualTo(GoalStatus.EM_ANDAMENTO);
        assertThat(goal.getCurrentValue()).isEqualByComparingTo("5.00");
    }

    @Test
    void addingALogDoesNotReopenAManuallyCompletedGoal() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.CONCLUIDA);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(300L);

        service.recalculateProgress(goal, false);

        assertThat(goal.getStatus()).isEqualTo(GoalStatus.CONCLUIDA);
    }

    @Test
    void pausedGoalStaysPausedUntilItReachesTheTarget() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.PAUSADA);
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(60L);

        service.recalculateProgress(goal, false);

        assertThat(goal.getStatus()).isEqualTo(GoalStatus.PAUSADA);
    }

    // ----------------------------------------------------------------------- CRUD

    @Test
    void raisingTheTargetReopensAGoalThatIsNoLongerComplete() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.CONCLUIDA);
        when(goalRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(goal));
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(600L); // 10 h
        when(goalRepository.save(any(Goal.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(10L, new GoalUpdateRequestDTO("Meta", null, new BigDecimal("20"), null));

        assertThat(goal.getStatus()).isEqualTo(GoalStatus.EM_ANDAMENTO);
        assertThat(goal.getTargetValue()).isEqualByComparingTo("20");
    }

    @Test
    void loweringTheTargetBelowCurrentCompletesTheGoalAndChecksAchievements() {
        Goal goal = goal(MetricType.HORAS, "10", GoalStatus.EM_ANDAMENTO);
        when(goalRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(goal));
        when(studyLogRepository.sumMinutesByGoalId(10L)).thenReturn(300L); // 5 h
        when(goalRepository.save(any(Goal.class))).thenAnswer(inv -> inv.getArgument(0));

        service.update(10L, new GoalUpdateRequestDTO("Meta", null, new BigDecimal("4"), null));

        assertThat(goal.getStatus()).isEqualTo(GoalStatus.CONCLUIDA);
        verify(gamificationService).checkAndUnlock(USER_ID);
    }

    @Test
    void goalOfAnotherUserIsReportedAsNotFound() {
        when(goalRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
