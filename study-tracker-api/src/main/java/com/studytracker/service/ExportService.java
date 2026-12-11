package com.studytracker.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studytracker.dto.response.ExportDTO;
import com.studytracker.dto.response.MockExamDTO;
import com.studytracker.repository.MockExamRepository;
import com.studytracker.dto.response.GoalResponseDTO;
import com.studytracker.dto.response.StudyLogResponseDTO;
import com.studytracker.repository.GoalRepository;
import com.studytracker.repository.StudyLogRepository;

/** Exportacao do historico completo (backup) em JSON ou CSV (RF08). */
@Service
public class ExportService {

    private final GoalRepository goalRepository;
    private final StudyLogRepository studyLogRepository;
    private final ScheduleService scheduleService;
    private final MockExamRepository mockExamRepository;
    private final CurrentUserProvider currentUser;

    public ExportService(GoalRepository goalRepository,
                         StudyLogRepository studyLogRepository,
                         ScheduleService scheduleService,
                         MockExamRepository mockExamRepository,
                         CurrentUserProvider currentUser) {
        this.goalRepository = goalRepository;
        this.studyLogRepository = studyLogRepository;
        this.scheduleService = scheduleService;
        this.mockExamRepository = mockExamRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public ExportDTO exportAll() {
        Long userId = currentUser.getUserId();
        List<GoalResponseDTO> goals = goalRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId)
                .stream().map(GoalResponseDTO::from).toList();
        List<StudyLogResponseDTO> logs = studyLogRepository.findByGoalUserIdOrderByStudyDateAscIdAsc(userId)
                .stream().map(StudyLogResponseDTO::from).toList();
        List<MockExamDTO> exams = mockExamRepository.findByUserIdOrderByExamDateAscIdAsc(userId)
                .stream().map(MockExamDTO::from).toList();
        return new ExportDTO(LocalDateTime.now(), goals, logs, scheduleService.exportBackup(userId), exams);
    }

    public String goalsToCsv(List<GoalResponseDTO> goals) {
        StringBuilder csv = new StringBuilder(
                "id,title,category,metric_type,target_value,current_value,progress_percentage,deadline,status,created_at\r\n");
        for (GoalResponseDTO g : goals) {
            csv.append(row(g.id(), g.title(), g.category(), g.metricType(), g.targetValue(), g.currentValue(),
                    g.progressPercentage(), g.deadline(), g.status(), g.createdAt()));
        }
        return csv.toString();
    }

    public String logsToCsv(List<StudyLogResponseDTO> logs) {
        StringBuilder csv = new StringBuilder(
                "id,goal_id,goal_title,goal_category,study_date,duration_minutes,topic,questions_done,questions_right,notes,created_at\r\n");
        for (StudyLogResponseDTO l : logs) {
            csv.append(row(l.id(), l.goalId(), l.goalTitle(), l.goalCategory(), l.studyDate(), l.durationMinutes(),
                    l.topic(), l.questionsDone(), l.questionsRight(), l.notes(), l.createdAt()));
        }
        return csv.toString();
    }

    private static String row(Object... values) {
        return java.util.Arrays.stream(values)
                .map(ExportService::escape)
                .collect(Collectors.joining(",")) + "\r\n";
    }

    static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
