package com.studytracker.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.request.ScheduleBackupDTO;
import com.studytracker.dto.request.ScheduleItemRequestDTO;
import com.studytracker.dto.request.ScheduleRequestDTO;
import com.studytracker.dto.response.ScheduleResponseDTO;
import com.studytracker.entity.Goal;
import com.studytracker.entity.StudyLog;
import com.studytracker.entity.StudySchedule;
import com.studytracker.entity.StudyScheduleItem;
import com.studytracker.enums.ScheduleMode;
import com.studytracker.exception.BusinessException;
import com.studytracker.exception.ResourceNotFoundException;
import com.studytracker.repository.StudyLogRepository;
import com.studytracker.repository.StudyScheduleRepository;

/**
 * Cronograma de estudos (opcional). Dois modos:
 * <ul>
 * <li>SEMANAL: cada materia tem um dia fixo; a semana mostra o que foi feito e o que ficou para tras.</li>
 * <li>SEQUENCIAL: uma fila sem dia fixo; a materia da vez so muda quando e estudada (ou pulada).</li>
 * </ul>
 */
@Service
public class ScheduleService {

    private final StudyScheduleRepository scheduleRepository;
    private final StudyLogRepository studyLogRepository;
    private final GoalService goalService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public ScheduleService(StudyScheduleRepository scheduleRepository,
                           StudyLogRepository studyLogRepository,
                           GoalService goalService,
                           CurrentUserProvider currentUser,
                           Clock clock) {
        this.scheduleRepository = scheduleRepository;
        this.studyLogRepository = studyLogRepository;
        this.goalService = goalService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /** O cronograma do usuario, ou vazio se ele nao criou um. */
    @Transactional(readOnly = true)
    public Optional<ScheduleResponseDTO> get() {
        return scheduleRepository.findById(currentUser.getUserId()).map(this::toResponse);
    }

    /** Cronograma de outra pessoa (lembretes agendados, fora de uma requisicao). */
    @Transactional(readOnly = true)
    public Optional<ScheduleResponseDTO> getFor(Long userId) {
        return scheduleRepository.findById(userId).map(this::toResponse);
    }

    /** Cria ou substitui o cronograma. No SEQUENCIAL, a materia da vez e mantida se ainda existir. */
    @Transactional
    public ScheduleResponseDTO save(ScheduleRequestDTO dto) {
        Long userId = currentUser.getUserId();
        boolean semanal = dto.mode() == ScheduleMode.SEMANAL;
        if (semanal && dto.items().stream().anyMatch(i -> i.dayOfWeek() == null)) {
            throw new BusinessException("No cronograma semanal, escolha o dia da semana de cada matéria");
        }

        StudySchedule schedule = scheduleRepository.findById(userId).orElseGet(() -> new StudySchedule(userId));
        boolean modeChanged = schedule.getMode() != dto.mode();

        List<StudyScheduleItem> items = new ArrayList<>();
        for (ScheduleItemRequestDTO itemDto : dto.items()) {
            Goal goal = itemDto.goalId() == null ? null : goalService.findOwned(itemDto.goalId());
            items.add(newItem(itemDto.subject(), goal, itemDto.dayOfWeek(), semanal));
        }
        replaceItems(schedule, dto.mode(), items);
        if (semanal || modeChanged) {
            schedule.setCurrentPosition(0);
            schedule.setCompletedCycles(0);
        } else if (schedule.getCurrentPosition() >= items.size()) {
            schedule.setCurrentPosition(0);
        }
        return toResponse(scheduleRepository.save(schedule));
    }

    /**
     * Restauracao de backup: substitui o cronograma do usuario pelo do arquivo, inclusive a materia da vez.
     *
     * @param goalsByBackupId metas recriadas, pelo id que tinham no arquivo (ja validado pelo ImportService)
     */
    @Transactional
    public void restore(Long userId, ScheduleBackupDTO backup, Map<Long, Goal> goalsByBackupId) {
        boolean semanal = backup.mode() == ScheduleMode.SEMANAL;
        StudySchedule schedule = scheduleRepository.findById(userId).orElseGet(() -> new StudySchedule(userId));

        List<StudyScheduleItem> items = new ArrayList<>();
        for (ScheduleBackupDTO.Item item : backup.items()) {
            Goal goal = item.goalId() == null ? null : goalsByBackupId.get(item.goalId());
            items.add(newItem(item.subject(), goal, item.dayOfWeek(), semanal));
        }
        replaceItems(schedule, backup.mode(), items);

        int position = backup.currentPosition() == null ? 0 : backup.currentPosition();
        int cycles = backup.completedCycles() == null ? 0 : backup.completedCycles();
        schedule.setCurrentPosition(semanal || position >= items.size() ? 0 : position);
        schedule.setCompletedCycles(semanal ? 0 : cycles);
        scheduleRepository.save(schedule);
    }

    /** O cronograma no formato do backup, ou null se o usuario nao tem um. */
    @Transactional(readOnly = true)
    public ScheduleBackupDTO exportBackup(Long userId) {
        return scheduleRepository.findById(userId).map(ScheduleBackupDTO::from).orElse(null);
    }

    private static StudyScheduleItem newItem(String subject, Goal goal, Integer dayOfWeek, boolean semanal) {
        StudyScheduleItem item = new StudyScheduleItem();
        item.setSubject(subject.trim());
        item.setGoal(goal);
        item.setDayOfWeek(semanal ? dayOfWeek : null);
        return item;
    }

    /** Troca as materias; no SEMANAL ordena por dia da semana (estavel: dentro do dia, a ordem recebida). */
    private static void replaceItems(StudySchedule schedule, ScheduleMode mode, List<StudyScheduleItem> items) {
        if (mode == ScheduleMode.SEMANAL) {
            items.sort((a, b) -> Integer.compare(a.getDayOfWeek(), b.getDayOfWeek()));
        }
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setSortOrder(i);
        }
        schedule.setMode(mode);
        schedule.getItems().clear();
        schedule.getItems().addAll(items);
    }

    @Transactional
    public void delete() {
        scheduleRepository.findById(currentUser.getUserId()).ifPresent(scheduleRepository::delete);
    }

    /** SEQUENCIAL: conclui (ou pula) a materia da vez sem registrar sessao. */
    @Transactional
    public ScheduleResponseDTO advance() {
        StudySchedule schedule = findSequential();
        moveForward(schedule);
        return toResponse(scheduleRepository.save(schedule));
    }

    /** SEQUENCIAL: desfaz o ultimo avanco (volta para a materia anterior). */
    @Transactional
    public ScheduleResponseDTO back() {
        StudySchedule schedule = findSequential();
        int size = schedule.getItems().size();
        if (schedule.getCurrentPosition() > 0) {
            schedule.setCurrentPosition(schedule.getCurrentPosition() - 1);
        } else if (schedule.getCompletedCycles() > 0) {
            schedule.setCurrentPosition(size - 1);
            schedule.setCompletedCycles(schedule.getCompletedCycles() - 1);
        } else {
            throw new BusinessException("Você já está na primeira matéria do cronograma");
        }
        return toResponse(scheduleRepository.save(schedule));
    }

    /**
     * Chamado ao registrar uma sessao. No SEQUENCIAL, se a sessao for da materia da vez, a fila avanca.
     *
     * @return a proxima materia, se a fila avancou; vazio caso contrario
     */
    @Transactional
    public Optional<String> onStudyLogged(Long userId, Goal goal) {
        Optional<StudySchedule> found = scheduleRepository.findById(userId);
        if (found.isEmpty() || found.get().getMode() != ScheduleMode.SEQUENCIAL) {
            return Optional.empty();
        }
        StudySchedule schedule = found.get();
        if (!ScheduleMatcher.matches(currentItem(schedule), goal)) {
            return Optional.empty();
        }
        moveForward(schedule);
        scheduleRepository.save(schedule);
        return Optional.of(currentItem(schedule).getSubject());
    }

    private StudySchedule findSequential() {
        StudySchedule schedule = scheduleRepository.findById(currentUser.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Você ainda não criou um cronograma"));
        if (schedule.getMode() != ScheduleMode.SEQUENCIAL) {
            throw new BusinessException("Só o cronograma sequencial tem matéria da vez");
        }
        return schedule;
    }

    private static StudyScheduleItem currentItem(StudySchedule schedule) {
        return schedule.getItems().get(schedule.getCurrentPosition());
    }

    private static void moveForward(StudySchedule schedule) {
        int next = schedule.getCurrentPosition() + 1;
        if (next >= schedule.getItems().size()) {
            next = 0;
            schedule.setCompletedCycles(schedule.getCompletedCycles() + 1);
        }
        schedule.setCurrentPosition(next);
    }

    private ScheduleResponseDTO toResponse(StudySchedule schedule) {
        LocalDate today = LocalDate.now(clock);
        List<StudyScheduleItem> items = schedule.getItems();
        List<ScheduleResponseDTO.Item> itemDtos = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            StudyScheduleItem item = items.get(i);
            Goal goal = item.getGoal();
            itemDtos.add(new ScheduleResponseDTO.Item(item.getId(), i, item.getSubject(),
                    goal == null ? null : goal.getId(), goal == null ? null : goal.getTitle(), item.getDayOfWeek()));
        }

        if (schedule.getMode() == ScheduleMode.SEQUENCIAL) {
            StudyScheduleItem current = currentItem(schedule);
            List<ScheduleResponseDTO.Entry> todayItems = List.of(entry(current, false));
            return new ScheduleResponseDTO(schedule.getMode(), today, itemDtos, todayItems, List.of(),
                    schedule.getCurrentPosition(), schedule.getCompletedCycles());
        }

        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<StudyLog> logs = studyLogRepository.findByGoalUserIdAndStudyDateBetween(
                schedule.getUserId(), monday, monday.plusDays(6));

        List<ScheduleResponseDTO.Day> week = new ArrayList<>();
        List<ScheduleResponseDTO.Entry> todayItems = List.of();
        for (int d = 0; d < 7; d++) {
            LocalDate date = monday.plusDays(d);
            int dayOfWeek = date.getDayOfWeek().getValue();
            List<ScheduleResponseDTO.Entry> entries = items.stream()
                    .filter(item -> item.getDayOfWeek() == dayOfWeek)
                    .map(item -> entry(item, logs.stream().anyMatch(
                            log -> log.getStudyDate().equals(date) && ScheduleMatcher.matches(item, log.getGoal()))))
                    .toList();
            week.add(new ScheduleResponseDTO.Day(date, dayOfWeek, entries));
            if (date.equals(today)) {
                todayItems = entries;
            }
        }
        return new ScheduleResponseDTO(schedule.getMode(), today, itemDtos, todayItems, week, null, null);
    }

    private static ScheduleResponseDTO.Entry entry(StudyScheduleItem item, boolean done) {
        return new ScheduleResponseDTO.Entry(item.getId(), item.getSubject(),
                item.getGoal() == null ? null : item.getGoal().getId(), done);
    }
}
