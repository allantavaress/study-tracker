package com.studytracker.dto.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.studytracker.entity.StudySchedule;
import com.studytracker.enums.ScheduleMode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Cronograma dentro do arquivo de backup (exportado e importado no mesmo formato).
 * goalId aponta para o id da meta no proprio arquivo; na importacao vira a meta recriada.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScheduleBackupDTO(
        @NotNull(message = "Cronograma sem modo no arquivo")
        ScheduleMode mode,

        @PositiveOrZero(message = "Posição do cronograma inválida no arquivo")
        Integer currentPosition,

        @PositiveOrZero(message = "Voltas do cronograma inválidas no arquivo")
        Integer completedCycles,

        @NotEmpty(message = "Cronograma sem matérias no arquivo")
        @Size(max = 50, message = "Cronograma com mais de 50 matérias no arquivo")
        List<@Valid @NotNull Item> items) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @NotBlank(message = "Matéria do cronograma sem nome no arquivo")
            @Size(max = 80, message = "Matéria do cronograma com mais de 80 caracteres")
            String subject,

            Long goalId,

            @Min(value = 1, message = "Dia da semana inválido no cronograma do arquivo")
            @Max(value = 7, message = "Dia da semana inválido no cronograma do arquivo")
            Integer dayOfWeek) {
    }

    public static ScheduleBackupDTO from(StudySchedule schedule) {
        List<Item> items = schedule.getItems().stream()
                .map(i -> new Item(i.getSubject(), i.getGoal() == null ? null : i.getGoal().getId(), i.getDayOfWeek()))
                .toList();
        return new ScheduleBackupDTO(schedule.getMode(), schedule.getCurrentPosition(), schedule.getCompletedCycles(),
                items);
    }
}
