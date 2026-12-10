package com.studytracker.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.response.ExportDTO;
import com.studytracker.exception.BusinessException;
import com.studytracker.service.ExportService;

import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/export")
@Tag(name = "Exportacao")
public class ExportController {

    private static final String UTF8_BOM = "﻿";

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    /**
     * format=json  -> metas + registros em um unico arquivo.
     * format=csv   -> type=logs (padrao) ou type=goals.
     */
    @GetMapping
    public ResponseEntity<?> export(@RequestParam(defaultValue = "json") String format,
                                    @RequestParam(defaultValue = "logs") String type) {
        String today = LocalDate.now().toString();
        ExportDTO data = exportService.exportAll();

        return switch (format.toLowerCase(Locale.ROOT)) {
            case "json" -> ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, attachment("study-tracker-" + today + ".json"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(data);
            case "csv" -> {
                String body = switch (type.toLowerCase(Locale.ROOT)) {
                    case "logs" -> exportService.logsToCsv(data.studyLogs());
                    case "goals" -> exportService.goalsToCsv(data.goals());
                    default -> throw new BusinessException("Tipo de exportação inválido: use 'logs' ou 'goals'");
                };
                yield ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                attachment("study-tracker-" + type.toLowerCase(Locale.ROOT) + "-" + today + ".csv"))
                        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                        .body((UTF8_BOM + body).getBytes(StandardCharsets.UTF_8));
            }
            default -> throw new BusinessException("Formato de exportação inválido: use 'json' ou 'csv'");
        };
    }

    private static String attachment(String filename) {
        return ContentDisposition.attachment().filename(filename).build().toString();
    }
}
