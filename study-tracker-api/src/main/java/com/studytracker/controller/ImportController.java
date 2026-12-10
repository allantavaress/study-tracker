package com.studytracker.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studytracker.dto.request.ImportRequestDTO;
import com.studytracker.dto.response.ImportResultDTO;
import com.studytracker.service.ImportService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/import")
@Tag(name = "Exportacao")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    /** Restaura um backup JSON. replace=true apaga as metas e registros atuais antes. */
    @PostMapping
    public ImportResultDTO importBackup(@Valid @RequestBody ImportRequestDTO backup,
                                        @RequestParam(defaultValue = "false") boolean replace) {
        return importService.importBackup(backup, replace);
    }
}
