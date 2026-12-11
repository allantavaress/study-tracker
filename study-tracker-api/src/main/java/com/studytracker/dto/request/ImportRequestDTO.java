package com.studytracker.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.studytracker.enums.GoalStatus;
import com.studytracker.enums.MetricType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Arquivo de backup gerado por GET /api/export?format=json. Campos calculados (progresso, titulo da meta
 * no registro...) sao ignorados: tudo e recalculado a partir dos registros ao importar.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ImportRequestDTO(
        @NotNull(message = "O arquivo não tem a lista de metas ('goals')")
        @Size(max = 2000, message = "O arquivo tem metas demais (máximo 2000)")
        List<@Valid @NotNull GoalItem> goals,

        @NotNull(message = "O arquivo não tem a lista de registros ('studyLogs')")
        @Size(max = 100000, message = "O arquivo tem registros demais (máximo 100000)")
        List<@Valid @NotNull LogItem> studyLogs,

        /** Opcional: backups antigos (ou de quem nao tinha cronograma) nao tem; o cronograma atual fica como esta. */
        @Valid
        ScheduleBackupDTO schedule,

        /** Opcional (backups antigos nao tem). Quando vem, substitui os simulados atuais. */
        @Size(max = 5000, message = "O arquivo tem simulados demais (máximo 5000)")
        List<@Valid @NotNull MockExamRequestDTO> mockExams) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GoalItem(
            @NotNull(message = "Meta sem id no arquivo")
            Long id,

            @NotBlank(message = "Meta sem título no arquivo")
            @Size(max = 150, message = "Título de meta com mais de 150 caracteres")
            String title,

            @NotBlank(message = "Meta sem categoria no arquivo")
            @Size(max = 80, message = "Categoria com mais de 80 caracteres")
            String category,

            @NotNull(message = "Meta sem tipo de métrica no arquivo")
            MetricType metricType,

            @NotNull(message = "Meta sem valor alvo no arquivo")
            @Positive(message = "Valor alvo inválido no arquivo")
            @Digits(integer = 8, fraction = 2, message = "Valor alvo fora do limite no arquivo")
            BigDecimal targetValue,

            LocalDate deadline,
            GoalStatus status,
            LocalDateTime createdAt) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LogItem(
            @NotNull(message = "Registro sem meta (goalId) no arquivo")
            Long goalId,

            @NotNull(message = "Registro sem data no arquivo")
            LocalDate studyDate,

            @NotNull(message = "Registro sem duração no arquivo")
            @Positive(message = "Duração inválida no arquivo")
            Integer durationMinutes,

            @PositiveOrZero(message = "Quantidade de questões inválida no arquivo")
            Integer questionsDone,

            @PositiveOrZero(message = "Quantidade de acertos inválida no arquivo")
            Integer questionsRight,

            @NotBlank(message = "Registro sem tópico no arquivo")
            @Size(max = 150, message = "Tópico com mais de 150 caracteres")
            String topic,

            @Size(max = 5000, message = "Anotação com mais de 5000 caracteres")
            String notes,

            LocalDateTime createdAt) {
    }
}
