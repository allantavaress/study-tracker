package com.studytracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.ImportRequestDTO;
import com.studytracker.dto.request.MockExamRequestDTO;
import com.studytracker.entity.MockExam;
import com.studytracker.repository.MockExamRepository;
import com.studytracker.dto.request.ScheduleBackupDTO;
import com.studytracker.enums.ScheduleMode;
import com.studytracker.dto.response.AchievementResponseDTO;
import com.studytracker.dto.response.ImportResultDTO;
import com.studytracker.entity.Goal;
import com.studytracker.entity.StudyLog;
import com.studytracker.entity.User;
import com.studytracker.enums.GoalStatus;
import com.studytracker.exception.ApiException;
import com.studytracker.exception.BusinessException;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.UserRepository;

/**
 * Restaura um backup JSON (o mesmo formato de GET /api/export?format=json) na conta do usuario logado.
 * Tudo acontece numa unica transacao: se algo no arquivo for invalido, nada e gravado.
 */
@Service
public class ImportService {

    private final GoalRepository goalRepository;
    private final StudyLogRepository studyLogRepository;
    private final UserRepository userRepository;
    private final GoalService goalService;
    private final GamificationService gamificationService;
    private final ScheduleService scheduleService;
    private final MockExamRepository mockExamRepository;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ImportService(GoalRepository goalRepository,
                         StudyLogRepository studyLogRepository,
                         UserRepository userRepository,
                         GoalService goalService,
                         GamificationService gamificationService,
                         ScheduleService scheduleService,
                         MockExamRepository mockExamRepository,
                         CurrentUserProvider currentUser,
                         Clock clock) {
        this.goalRepository = goalRepository;
        this.studyLogRepository = studyLogRepository;
        this.userRepository = userRepository;
        this.goalService = goalService;
        this.gamificationService = gamificationService;
        this.scheduleService = scheduleService;
        this.mockExamRepository = mockExamRepository;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * @param replace false: so importa numa conta sem metas (evita duplicar tudo ao importar duas vezes).
     *                true: apaga as metas e registros atuais antes de importar. Conquistas ja obtidas ficam.
     */
    @Transactional
    public ImportResultDTO importBackup(ImportRequestDTO backup, boolean replace) {
        Long userId = currentUser.getUserId();
        validate(backup);

        List<Goal> existing = goalRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId);
        if (!existing.isEmpty()) {
            if (!replace) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Sua conta já tem metas. Para restaurar este backup, escolha substituir os dados atuais.");
            }
            goalRepository.deleteAll(existing); // registros caem junto (ON DELETE CASCADE)
            goalRepository.flush();
        }

        User user = userRepository.getReferenceById(userId);
        Map<Long, Goal> goalsByBackupId = new HashMap<>();
        for (ImportRequestDTO.GoalItem item : backup.goals()) {
            Goal goal = new Goal();
            goal.setUser(user);
            goal.setTitle(item.title().trim());
            goal.setCategory(item.category().trim());
            goal.setMetricType(item.metricType());
            goal.setTargetValue(item.targetValue());
            goal.setDeadline(item.deadline());
            goal.setStatus(item.status() == null ? GoalStatus.EM_ANDAMENTO : item.status());
            goal.setCreatedAt(item.createdAt());
            goalsByBackupId.put(item.id(), goalRepository.save(goal));
        }

        List<StudyLog> logs = new ArrayList<>(backup.studyLogs().size());
        for (ImportRequestDTO.LogItem item : backup.studyLogs()) {
            StudyLog log = new StudyLog();
            log.setGoal(goalsByBackupId.get(item.goalId()));
            log.setStudyDate(item.studyDate());
            log.setDurationMinutes(item.durationMinutes());
            log.setQuestionsDone(item.questionsDone() == null ? 0 : item.questionsDone());
            log.setQuestionsRight(item.questionsRight() == null ? 0 : item.questionsRight());
            log.setTopic(item.topic().trim());
            log.setNotes(item.notes() == null || item.notes().isBlank() ? null : item.notes().trim());
            log.setCreatedAt(item.createdAt());
            logs.add(log);
        }
        studyLogRepository.saveAll(logs);
        studyLogRepository.flush();

        // Progresso, ofensiva e conquistas sempre recalculados a partir dos registros (regra 3)
        for (Goal goal : goalsByBackupId.values()) {
            goalService.recalculateProgress(goal, false);
        }
        goalRepository.flush();
        gamificationService.recalculateStats(userId);
        List<AchievementResponseDTO> unlocked = gamificationService.checkAndUnlock(userId);

        boolean scheduleImported = backup.schedule() != null;
        if (scheduleImported) {
            scheduleService.restore(userId, backup.schedule(), goalsByBackupId);
        }

        if (backup.mockExams() != null) {
            mockExamRepository.deleteByUserId(userId);
            mockExamRepository.flush();
            for (MockExamRequestDTO item : backup.mockExams()) {
                if (item.correctAnswers() > item.totalQuestions()) continue;
                MockExam exam = new MockExam();
                exam.setUserId(userId);
                exam.setTitle(item.title().trim());
                exam.setExamDate(item.examDate());
                exam.setTotalQuestions(item.totalQuestions());
                exam.setCorrectAnswers(item.correctAnswers());
                exam.setDurationMinutes(item.durationMinutes());
                exam.setNotes(item.notes() == null || item.notes().isBlank() ? null : item.notes().trim());
                exam.setCreatedAt(LocalDateTime.now(clock));
                mockExamRepository.save(exam);
            }
        }

        return new ImportResultDTO(goalsByBackupId.size(), logs.size(), scheduleImported, unlocked);
    }

    private void validate(ImportRequestDTO backup) {
        Map<Long, Boolean> goalIds = new HashMap<>();
        for (ImportRequestDTO.GoalItem goal : backup.goals()) {
            if (goalIds.put(goal.id(), Boolean.TRUE) != null) {
                throw new BusinessException("Arquivo inválido: a meta " + goal.id() + " aparece mais de uma vez.");
            }
        }
        LocalDate today = LocalDate.now(clock);
        for (ImportRequestDTO.LogItem log : backup.studyLogs()) {
            if (!goalIds.containsKey(log.goalId())) {
                throw new BusinessException(
                        "Arquivo inválido: há um registro da meta " + log.goalId() + ", que não está no arquivo.");
            }
            if (log.studyDate().isAfter(today)) {
                throw new BusinessException("Arquivo inválido: há um registro com data futura (" + log.studyDate() + ").");
            }
            int done = log.questionsDone() == null ? 0 : log.questionsDone();
            int right = log.questionsRight() == null ? 0 : log.questionsRight();
            if (right > done) {
                throw new BusinessException("Arquivo inválido: um registro tem mais acertos do que questões resolvidas.");
            }
        }
        ScheduleBackupDTO schedule = backup.schedule();
        if (schedule != null) {
            for (ScheduleBackupDTO.Item item : schedule.items()) {
                if (item.goalId() != null && !goalIds.containsKey(item.goalId())) {
                    throw new BusinessException("Arquivo inválido: o cronograma usa a meta " + item.goalId()
                            + ", que não está no arquivo.");
                }
                if (schedule.mode() == ScheduleMode.SEMANAL && item.dayOfWeek() == null) {
                    throw new BusinessException(
                            "Arquivo inválido: no cronograma de dias fixos, toda matéria precisa de um dia da semana.");
                }
            }
        }
    }
}
