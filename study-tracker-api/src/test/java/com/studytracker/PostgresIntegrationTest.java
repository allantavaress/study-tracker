package com.studytracker;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * Sobe um PostgreSQL 16 de verdade (sem Docker), roda as migrations Flyway e deixa o Hibernate
 * VALIDAR o esquema (ddl-auto=validate, como em producao). Depois faz um fluxo completo pela API.
 */
@SpringBootTest
class PostgresIntegrationTest {

    private static final EmbeddedPostgres POSTGRES;

    static {
        try {
            POSTGRES = EmbeddedPostgres.builder().start();
        } catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel iniciar o PostgreSQL embutido", e);
        }
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @AfterAll
    static void stop() throws IOException {
        POSTGRES.close();
    }

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    @Test
    void migrationsMatchTheEntitiesAndTheMainFlowWorks() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        MvcResult registered = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pg\",\"email\":\"pg@example.com\",\"password\":\"senha-forte-123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String token = "Bearer " + objectMapper.readTree(registered.getResponse().getContentAsString())
                .get("token").asText();

        MvcResult goal = mvc.perform(post("/api/goals").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Meta PG\",\"category\":\"Banco\",\"metricType\":\"HORAS\",\"targetValue\":2}"))
                .andExpect(status().isCreated())
                .andReturn();
        long goalId = objectMapper.readTree(goal.getResponse().getContentAsString()).get("id").asLong();

        String today = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();
        mvc.perform(post("/api/study-logs").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":120,\"topic\":\"Indices\",\"questionsDone\":10,\"questionsRight\":8}"
                                .formatted(goalId, today)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalCompleted").value(true))
                .andExpect(jsonPath("$.newAchievements.length()").value(2)); // Primeiro Passo + Primeira Meta

        mvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.completedGoals").value(1));

        mvc.perform(get("/api/study-logs").param("category", "banco").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Cronograma (V5): grava, substitui (orphanRemoval) e le de volta no PostgreSQL real
        mvc.perform(put("/api/schedule").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"Banco\",\"goalId\":%d},{\"subject\":\"Redes\"}]}"
                                .formatted(goalId)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/schedule").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"SEMANAL\",\"items\":[{\"subject\":\"Banco\",\"goalId\":%d,\"dayOfWeek\":1}]}"
                                .formatted(goalId)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/schedule").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.week.length()").value(7));

        // Ranking (V6/V8): consultas nativas, setas, meta do grupo e hall da fama no PostgreSQL real
        mvc.perform(get("/api/ranking").param("period", "MONTH").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].minutes").value(120));
        mvc.perform(get("/api/ranking/hall-of-fame").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications/unread").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        // Push (V9): chave VAPID gerada e guardada no banco
        mvc.perform(get("/api/push/public-key").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        // V10: revisoes, simulados, desafios, reacoes, perfil e graficos no PostgreSQL real
        long userId = objectMapper.readTree(registered.getResponse().getContentAsString()).get("user").get("id").asLong();
        long logId = objectMapper.readTree(mvc.perform(get("/api/study-logs").header(HttpHeaders.AUTHORIZATION, token))
                .andReturn().getResponse().getContentAsString()).get("content").get(0).get("id").asLong();
        mvc.perform(post("/api/reviews/from-log/" + logId).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upcoming.length()").value(3));
        mvc.perform(post("/api/mock-exams").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Simulado PG\",\"examDate\":\"%s\",\"totalQuestions\":40,\"correctAnswers\":30}".formatted(today)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.percentage").value(75.0));
        mvc.perform(get("/api/stats/overview").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMinutes").value(120))
                .andExpect(jsonPath("$.accuracy").value(80.0));
        mvc.perform(get("/api/challenges").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk());
        mvc.perform(get("/api/ranking/reactions").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk());
        mvc.perform(get("/api/ranking/users/" + userId + "/profile").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMinutes").value(120));
        mvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordResetEnabled").value(false));

        mvc.perform(get("/api/export").param("format", "csv").param("type", "logs")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
    }
}
