package com.studytracker.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.studytracker.entity.Goal;
import com.studytracker.enums.GoalStatus;
import com.studytracker.enums.MetricType;
import com.studytracker.service.ProgressCalculator;

public record GoalResponseDTO(
        Long id,
        String title,
        String category,
        MetricType metricType,
        BigDecimal targetValue,
        BigDecimal currentValue,
        double progressPercentage,
        LocalDate deadline,
        GoalStatus status,
        LocalDateTime createdAt) {

    public static GoalResponseDTO from(Goal goal) {
        return new GoalResponseDTO(
                goal.getId(),
                goal.getTitle(),
                goal.getCategory(),
                goal.getMetricType(),
                goal.getTargetValue(),
                goal.getCurrentValue(),
                ProgressCalculator.percentage(goal.getCurrentValue(), goal.getTargetValue()),
                goal.getDeadline(),
                goal.getStatus(),
                goal.getCreatedAt());
    }
}
