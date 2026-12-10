package com.studytracker.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Teste ponta a ponta (Controller -> Service -> Repository -> banco) com as migrations Flyway reais
 * rodando em H2 (modo PostgreSQL).
 */
@SpringBootTest
@ActiveProfiles("test")
class StudyTrackerApiIntegrationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        // Todas as requisicoes deste teste vem autenticadas como o usuario 1 (criado pela migration V2).
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(jwt().jwt(token -> token.subject("1"))))
                .build();
        cleanDatabase();
    }

    private void cleanDatabase() {
        jdbc.update("delete from user_achievements");
        jdbc.update("delete from study_logs");
        jdbc.update("delete from goals");
        jdbc.update("update user_stats set current_streak = 0, longest_streak = 0, last_study_date = null, total_minutes = 0");
    }

    private LocalDate today() {
        return LocalDate.now(ZONE);
    }

    private long createGoal(String title, String category, String metric, double target) throws Exception {
        MvcResult result = mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","category":"%s","metricType":"%s","targetValue":%s}
                                """.formatted(title, category, metric, target)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String logJson(long goalId, LocalDate date, int minutes, int questionsDone, int questionsRight) {
        return """
                {"goalId":%d,"studyDate":"%s","durationMinutes":%d,"questionsDone":%d,"questionsRight":%d,
                 "topic":"Spring Data JPA","notes":"Pratica, com virgula"}
                """.formatted(goalId, date, minutes, questionsDone, questionsRight);
    }

    private MvcResult postLog(long goalId, LocalDate date, int minutes) throws Exception {
        return mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, date, minutes, 0, 0)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private long idOf(MvcResult result, String path) throws Exception {
        var node = objectMapper.readTree(result.getResponse().getContentAsString());
        for (String part : path.split("\\.")) {
            node = node.get(part);
        }
        return node.asLong();
    }

    @Test
    void fullStudyFlow() throws Exception {
        long goalId = createGoal("Dominar Spring Boot", "Programacao", "HORAS", 2);

        // Fluxo B: primeiro registro (60 min = 50% de 2h)
        MvcResult first = mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 60, 0, 0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalProgressPercentage").value(50.0))
                .andExpect(jsonPath("$.goalCompleted").value(false))
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.streakIncreased").value(true))
                .andExpect(jsonPath("$.newAchievements[*].code").value(hasItem("FIRST_STEP")))
                .andExpect(jsonPath("$.encouragementMessage")
                        .value(startsWith("Mais 1h registrada! Você já completou 50% da meta 'Dominar Spring Boot'.")))
                .andReturn();
        long firstLogId = idOf(first, "studyLog.id");

        // Registro retroativo de ontem: a ofensiva passa a 2 dias
        postLog(goalId, today().minusDays(1), 30);
        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(2))
                .andExpect(jsonPath("$.longestStreak").value(2))
                .andExpect(jsonPath("$.studiedMinutesToday").value(60))
                .andExpect(jsonPath("$.activeGoals.length()").value(1))
                .andExpect(jsonPath("$.activeGoals[0].currentValue").value(1.5))
                .andExpect(jsonPath("$.activeGoals[0].progressPercentage").value(75.0))
                .andExpect(jsonPath("$.recentLogs.length()").value(2))
                .andExpect(jsonPath("$.recentLogs[0].goalTitle").value("Dominar Spring Boot"))
                .andExpect(jsonPath("$.recentAchievements[0].code").exists());

        // Segundo registro de hoje: mesmo dia nao duplica a ofensiva e conclui a meta (2h)
        MvcResult third = mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 30, 0, 0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStreak").value(2))
                .andExpect(jsonPath("$.streakIncreased").value(false))
                .andExpect(jsonPath("$.goalCompleted").value(true))
                .andExpect(jsonPath("$.goalStatus").value("CONCLUIDA"))
                .andExpect(jsonPath("$.goalProgressPercentage").value(100.0))
                .andExpect(jsonPath("$.newAchievements[*].code").value(hasItem("FIRST_GOAL_DONE")))
                .andExpect(jsonPath("$.encouragementMessage").value(containsString("concluiu a meta")))
                .andReturn();
        long thirdLogId = idOf(third, "studyLog.id");

        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.activeGoals.length()").value(0))
                .andExpect(jsonPath("$.completedGoals").value(1));

        // Fluxo C: excluir o registro recalcula pelo SUM e reabre a meta
        mvc.perform(delete("/api/study-logs/" + thirdLogId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/goals/" + goalId))
                .andExpect(jsonPath("$.currentValue").value(1.5))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        // Filtros do historico
        mvc.perform(get("/api/study-logs").param("goalId", String.valueOf(goalId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].studyDate").value(today().toString()));
        mvc.perform(get("/api/study-logs").param("startDate", today().toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/study-logs").param("category", "programacao"))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/study-logs").param("category", "Idiomas"))
                .andExpect(jsonPath("$.totalElements").value(0));

        // Edicao de registro: 60 -> 90 min
        mvc.perform(put("/api/study-logs/" + firstLogId).contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 90, 0, 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(90));
        mvc.perform(get("/api/goals/" + goalId)).andExpect(jsonPath("$.currentValue").value(2.0))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        // Excluir a meta remove os registros em cascata
        mvc.perform(delete("/api/goals/" + goalId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/goals/" + goalId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/study-logs")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.studiedMinutesToday").value(0))
                .andExpect(jsonPath("$.currentStreak").value(0))
                // o recorde historico e preservado
                .andExpect(jsonPath("$.longestStreak").value(2));
    }

    @Test
    void questionsGoalUsesQuestionsDoneNotMinutes() throws Exception {
        long goalId = createGoal("Direito Constitucional", "Concurso", "QUESTOES", 200);

        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 45, 50, 40)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalProgressPercentage").value(25.0))
                .andExpect(jsonPath("$.encouragementMessage").value(startsWith("Mais 50 questões resolvidas!")));

        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.questionsToday").value(50))
                .andExpect(jsonPath("$.questionsWeek").value(50));
    }

    @Test
    void goalLifecycleAndStatus() throws Exception {
        long goalId = createGoal("Ingles", "Idiomas", "HORAS", 40);

        mvc.perform(put("/api/goals/" + goalId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Ingles B2\",\"targetValue\":60,\"deadline\":\"2027-06-30\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ingles B2"))
                .andExpect(jsonPath("$.targetValue").value(60.0))
                .andExpect(jsonPath("$.category").value("Idiomas"))
                .andExpect(jsonPath("$.deadline").value("2027-06-30"));

        mvc.perform(patch("/api/goals/" + goalId + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAUSADA\"}"))
                .andExpect(jsonPath("$.status").value("PAUSADA"));

        mvc.perform(get("/api/goals").param("status", "PAUSADA")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/goals").param("status", "EM_ANDAMENTO")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void validationAndErrorHandling() throws Exception {
        mvc.perform(post("/api/goals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" \",\"category\":\"X\",\"metricType\":\"HORAS\",\"targetValue\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.targetValue").exists());

        mvc.perform(post("/api/goals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\",\"category\":\"X\",\"metricType\":\"INVALIDO\",\"targetValue\":1}"))
                .andExpect(status().isBadRequest());

        long goalId = createGoal("Meta", "Cat", "HORAS", 10);

        // data futura
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today().plusDays(2), 30, 0, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A data do estudo nao pode ser futura"));

        // acertos maiores que resolvidas
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 30, 5, 9)))
                .andExpect(status().isBadRequest());

        // duracao invalida
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 0, 0, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists());

        // meta inexistente
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(99999, today(), 30, 0, 0)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/study-logs/99999")).andExpect(status().isNotFound());
    }

    @Test
    void streakRespectsMinimumMinutesPerDay() throws Exception {
        long goalId = createGoal("Meta", "Cat", "HORAS", 100);

        // 10 min (< 15 minimos): registra o estudo mas nao conta para a ofensiva
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 10, 0, 0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStreak").value(0))
                .andExpect(jsonPath("$.streakIncreased").value(false));

        // mais 10 min no mesmo dia: soma 20 min e passa a contar
        mvc.perform(post("/api/study-logs").contentType(MediaType.APPLICATION_JSON)
                        .content(logJson(goalId, today(), 10, 0, 0)))
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.streakIncreased").value(true));
    }

    @Test
    void achievementsCatalogAndExport() throws Exception {
        long goalId = createGoal("Meta", "Cat", "HORAS", 100);
        postLog(goalId, today(), 600); // 10 horas

        mvc.perform(get("/api/achievements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[?(@.code=='FOCUS_10H')].unlocked").value(true))
                .andExpect(jsonPath("$[?(@.code=='FOCUS_100H')].unlocked").value(false));

        mvc.perform(get("/api/export").param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(jsonPath("$.goals.length()").value(1))
                .andExpect(jsonPath("$.studyLogs.length()").value(1));

        MvcResult csv = mvc.perform(get("/api/export").param("format", "csv").param("type", "logs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();
        String body = new String(csv.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(body)
                .startsWith("﻿id,goal_id,goal_title")
                .contains("\"Pratica, com virgula\"");

        mvc.perform(get("/api/export").param("format", "xml")).andExpect(status().isBadRequest());
    }
}
