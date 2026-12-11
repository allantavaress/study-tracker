package com.studytracker.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Troca de senha, backup (exportar -> importar) e mapa de calor. */
@SpringBootTest
@ActiveProfiles("test")
class AccountFeaturesIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String register(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pessoa\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private static String email() {
        return "conta-" + UUID.randomUUID() + "@example.com";
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private long createGoal(String token, String title, String metric, int target) throws Exception {
        MvcResult result = mvc.perform(auth(post("/api/goals"), token).content(
                        "{\"title\":\"%s\",\"category\":\"Cat\",\"metricType\":\"%s\",\"targetValue\":%d}"
                                .formatted(title, metric, target)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void log(String token, long goalId, LocalDate date, int minutes, int questions) throws Exception {
        mvc.perform(auth(post("/api/study-logs"), token).content(
                        "{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":%d,\"topic\":\"T\",\"questionsDone\":%d,\"questionsRight\":0}"
                                .formatted(goalId, date, minutes, questions)))
                .andExpect(status().isCreated());
    }

    @Test
    void changePassword() throws Exception {
        String email = email();
        String token = register(email, "senha-antiga-1");

        mvc.perform(auth(put("/api/auth/password"), token)
                        .content("{\"currentPassword\":\"errada-123\",\"newPassword\":\"senha-nova-22\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A senha atual está incorreta."));
        mvc.perform(auth(put("/api/auth/password"), token)
                        .content("{\"currentPassword\":\"senha-antiga-1\",\"newPassword\":\"curta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());
        mvc.perform(auth(put("/api/auth/password"), token)
                        .content("{\"currentPassword\":\"senha-antiga-1\",\"newPassword\":\"senha-nova-22\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"senha-antiga-1\"}".formatted(email)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"senha-nova-22\"}".formatted(email)))
                .andExpect(status().isOk());

        // Sem token nao troca
        mvc.perform(put("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"senha-nova-22\",\"newPassword\":\"outra-senha-3\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void exportedBackupCanBeImportedIntoAnotherAccount() throws Exception {
        String alice = register(email(), "senha-da-alice-1");
        long hours = createGoal(alice, "Horas", "HORAS", 2);
        long questions = createGoal(alice, "Questoes", "QUESTOES", 500);
        log(alice, hours, TODAY.minusDays(1), 60, 0);
        log(alice, hours, TODAY, 60, 0);          // conclui a meta de horas
        log(alice, questions, TODAY, 30, 120);

        String backup = mvc.perform(auth(get("/api/export"), alice).param("format", "json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String bob = register(email(), "senha-do-bob-22");
        mvc.perform(auth(post("/api/import"), bob).content(backup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalsImported").value(2))
                .andExpect(jsonPath("$.studyLogsImported").value(3))
                .andExpect(jsonPath("$.newAchievements.length()").value(3)); // 1o passo, 1a meta, 100 questoes

        mvc.perform(auth(get("/api/goals"), bob))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.title=='Horas')].status").value("CONCLUIDA"))
                .andExpect(jsonPath("$[?(@.title=='Questoes')].currentValue").value(120.0));
        mvc.perform(auth(get("/api/dashboard"), bob))
                .andExpect(jsonPath("$.currentStreak").value(2))
                .andExpect(jsonPath("$.studiedMinutesToday").value(90));

        // Importar de novo sem "substituir" e recusado (evita duplicar)...
        mvc.perform(auth(post("/api/import"), bob).content(backup))
                .andExpect(status().isConflict());
        // ...e com replace=true substitui, sem duplicar
        mvc.perform(auth(post("/api/import"), bob).param("replace", "true").content(backup))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/api/goals"), bob)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(auth(get("/api/study-logs"), bob)).andExpect(jsonPath("$.totalElements").value(3));

        // Alice continua com os dados dela intactos
        mvc.perform(auth(get("/api/goals"), alice)).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void backupIncludesTheScheduleAndRestoresItLinkedToTheNewGoals() throws Exception {
        String alice = register(email(), "senha-da-alice-1");
        long mat = createGoal(alice, "Funcoes", "HORAS", 50);
        createGoal(alice, "Outra", "HORAS", 50);
        mvc.perform(auth(put("/api/schedule"), alice).content("""
                        {"mode":"SEQUENCIAL","items":[
                          {"subject":"Matematica","goalId":%d},{"subject":"Portugues"},{"subject":"Fisica"}]}
                        """.formatted(mat)))
                .andExpect(status().isOk());
        mvc.perform(auth(post("/api/schedule/advance"), alice)).andExpect(status().isOk());

        String backup = mvc.perform(auth(get("/api/export"), alice).param("format", "json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schedule.mode").value("SEQUENCIAL"))
                .andExpect(jsonPath("$.schedule.currentPosition").value(1))
                .andExpect(jsonPath("$.schedule.items.length()").value(3))
                .andExpect(jsonPath("$.schedule.items[0].goalId").value(mat))
                .andReturn().getResponse().getContentAsString();

        String bob = register(email(), "senha-do-bob-22");
        mvc.perform(auth(post("/api/import"), bob).content(backup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduleImported").value(true));

        long bobsMat = -1;
        for (JsonNode goal : objectMapper.readTree(mvc.perform(auth(get("/api/goals"), bob)).andReturn()
                .getResponse().getContentAsString())) {
            if (goal.get("title").asText().equals("Funcoes")) {
                bobsMat = goal.get("id").asLong();
            }
        }
        assertThat(bobsMat).isPositive().isNotEqualTo(mat);

        mvc.perform(auth(get("/api/schedule"), bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("SEQUENCIAL"))
                .andExpect(jsonPath("$.currentPosition").value(1))
                .andExpect(jsonPath("$.items[0].subject").value("Matematica"))
                .andExpect(jsonPath("$.items[0].goalId").value(bobsMat)) // ligado a meta recriada do Bob
                .andExpect(jsonPath("$.items[1].goalId").doesNotExist());

        // Substituir com um backup sem cronograma (formato antigo) mantem o cronograma atual
        com.fasterxml.jackson.databind.node.ObjectNode tree = (com.fasterxml.jackson.databind.node.ObjectNode) objectMapper.readTree(backup);
        tree.remove("schedule");
        String oldFormat = objectMapper.writeValueAsString(tree);
        assertThat(oldFormat).doesNotContain("\"schedule\"");
        mvc.perform(auth(post("/api/import"), bob).param("replace", "true").content(oldFormat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scheduleImported").value(false));
        mvc.perform(auth(get("/api/schedule"), bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3));

        // Quem nao tem cronograma exporta schedule = null
        String carol = register(email(), "senha-da-carol-3");
        mvc.perform(auth(get("/api/export"), carol).param("format", "json"))
                .andExpect(jsonPath("$.schedule").doesNotExist());
    }

    @Test
    void backupWithAnInvalidScheduleIsRejected() throws Exception {
        String token = register(email(), "senha-forte-123");
        mvc.perform(auth(post("/api/import"), token).content("""
                        {"goals":[{"id":1,"title":"A","category":"C","metricType":"HORAS","targetValue":5}],
                         "studyLogs":[],
                         "schedule":{"mode":"SEQUENCIAL","items":[{"subject":"X","goalId":7}]}}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("meta 7")));
        mvc.perform(auth(post("/api/import"), token).content("""
                        {"goals":[],"studyLogs":[],"schedule":{"mode":"SEMANAL","items":[{"subject":"X"}]}}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/goals"), token)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(auth(get("/api/schedule"), token)).andExpect(status().isNoContent());
    }

    @Test
    void invalidBackupIsRejectedAndNothingIsSaved() throws Exception {
        String token = register(email(), "senha-forte-123");

        mvc.perform(auth(post("/api/import"), token).content("""
                        {"goals":[{"id":1,"title":"A","category":"C","metricType":"HORAS","targetValue":5}],
                         "studyLogs":[{"goalId":99,"studyDate":"2026-01-01","durationMinutes":30,"topic":"x"}]}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("meta 99")));

        mvc.perform(auth(post("/api/import"), token).content("{\"goals\":[{\"id\":1}],\"studyLogs\":[]}"))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(post("/api/import"), token).content("nao e json"))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(get("/api/goals"), token)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void dashboardWarnsWhenTheStreakIsAtRisk() throws Exception {
        String token = register(email(), "senha-forte-123");
        mvc.perform(auth(get("/api/dashboard"), token))
                .andExpect(jsonPath("$.streakAtRisk").value(false)) // sem ofensiva, nada a perder
                .andExpect(jsonPath("$.minStreakMinutes").value(15));

        long goal = createGoal(token, "Meta", "HORAS", 100);
        log(token, goal, TODAY.minusDays(1), 30, 0);
        mvc.perform(auth(get("/api/dashboard"), token))
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.streakAtRisk").value(true));

        log(token, goal, TODAY, 10, 0); // abaixo do minimo: ainda em risco
        mvc.perform(auth(get("/api/dashboard"), token)).andExpect(jsonPath("$.streakAtRisk").value(true));

        log(token, goal, TODAY, 10, 0); // 20 min hoje: garantido
        mvc.perform(auth(get("/api/dashboard"), token))
                .andExpect(jsonPath("$.currentStreak").value(2))
                .andExpect(jsonPath("$.streakAtRisk").value(false));
    }

    @Test
    void heatmapHasOneEntryPerDayWithLevels() throws Exception {
        String token = register(email(), "senha-forte-123");
        long goal = createGoal(token, "Meta", "HORAS", 100);
        log(token, goal, TODAY, 150, 0);              // nivel 4
        log(token, goal, TODAY.minusDays(1), 10, 0);  // abaixo do minimo da ofensiva: nivel 1
        log(token, goal, TODAY.minusDays(2), 45, 0);  // nivel 2
        log(token, goal, TODAY.minusDays(40), 90, 0); // fora do periodo de 30 dias

        mvc.perform(auth(get("/api/stats/heatmap"), token).param("days", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(30))
                .andExpect(jsonPath("$.endDate").value(TODAY.toString()))
                .andExpect(jsonPath("$.startDate").value(TODAY.minusDays(29).toString()))
                .andExpect(jsonPath("$.activeDays").value(3))
                .andExpect(jsonPath("$.totalMinutes").value(205))
                .andExpect(jsonPath("$.days[29].level").value(4))
                .andExpect(jsonPath("$.days[28].level").value(1))
                .andExpect(jsonPath("$.days[28].countsForStreak").value(false))
                .andExpect(jsonPath("$.days[27].level").value(2))
                .andExpect(jsonPath("$.days[0].level").value(0));

        mvc.perform(auth(get("/api/stats/heatmap"), token).param("days", "5000"))
                .andExpect(status().isBadRequest());
    }
}
