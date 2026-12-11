package com.studytracker.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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

/** Desafios, reacoes, perfil, revisoes, simulados e graficos. */
@SpringBootTest
@ActiveProfiles("test")
class PacoteMelhoriasIntegrationTest {

    private static final String ADMIN_EMAIL = "admin-ranking@example.com";
    private static final String PASSWORD = "senha-forte-123";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    MockMvc mvc;

    private record Account(String token, long id) {
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    // ------------------------------------------------------------------ desafios

    @Test
    void challengesShowProgressAndCelebrateWhoCompletes() throws Exception {
        String admin = adminToken();
        Account dani = register("Dani Desafio");
        mvc.perform(auth(post("/api/admin/challenges"), dani.token())
                        .content("{\"title\":\"x\",\"metric\":\"QUESTIONS\",\"target\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/admin/challenges"), admin).content("{\"title\":\"\",\"metric\":\"QUESTIONS\",\"target\":0}"))
                .andExpect(status().isBadRequest());

        String title = "Questões " + UUID.randomUUID().toString().substring(0, 6);
        JsonNode weeks = json(mvc.perform(auth(post("/api/admin/challenges"), admin)
                        .content("{\"title\":\"%s\",\"metric\":\"QUESTIONS\",\"target\":30}".formatted(title)))
                .andExpect(status().isOk()).andReturn());
        long id = findChallenge(weeks.get(0), title).get("id").asLong();
        JsonNode next = json(mvc.perform(auth(post("/api/admin/challenges"), admin)
                        .content("{\"title\":\"Próxima\",\"metric\":\"MINUTES\",\"target\":600,\"nextWeek\":true}"))
                .andExpect(status().isOk()).andReturn());
        assertThat(findChallenge(next.get(1), "Próxima")).isNotNull();

        long goal = createGoal(dani);
        log(dani, goal, TODAY, 30, 20, 15, "Funções");
        JsonNode mine = findChallenge(json(mvc.perform(auth(get("/api/challenges"), dani.token())).andReturn()), title);
        assertThat(mine.get("myValue").asLong()).isEqualTo(20);
        assertThat(mine.get("myDone").asBoolean()).isFalse();
        assertThat(unread(dani)).noneSatisfy(n -> assertThat(n.get("message").asText()).contains(title));

        log(dani, goal, TODAY, 10, 10, 5, "Funções");
        mine = findChallenge(json(mvc.perform(auth(get("/api/challenges"), dani.token())).andReturn()), title);
        assertThat(mine.get("myDone").asBoolean()).isTrue();
        assertThat(mine.get("completedCount").asInt()).isGreaterThanOrEqualTo(1);
        JsonNode progress = null;
        for (JsonNode p : mine.get("participants")) {
            if (p.get("userId").asLong() == dani.id()) progress = p;
        }
        assertThat(progress.get("done").asBoolean()).isTrue();
        assertThat(progress.get("isCurrentUser").asBoolean()).isTrue();
        assertThat(unread(dani)).anySatisfy(n -> assertThat(n.get("message").asText())
                .isEqualTo("🏅 Desafio da semana cumprido: " + title + "! Seu selo já aparece no ranking."));

        for (JsonNode week : json(mvc.perform(auth(get("/api/admin/challenges"), admin)).andReturn())) {
            for (JsonNode item : week.get("items")) {
                mvc.perform(auth(delete("/api/admin/challenges/" + item.get("id").asLong()), admin)).andExpect(status().isOk());
            }
        }
        mvc.perform(auth(delete("/api/admin/challenges/" + id), admin)).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ reacoes e perfil

    @Test
    void reactionsToggleAndNotifyOncePerDay() throws Exception {
        Account eva = register("Eva Reage");
        Account fabio = register("Fabio Recebe");

        mvc.perform(auth(post("/api/ranking/reactions"), eva.token())
                .content("{\"toUserId\":%d,\"emoji\":\"🤡\"}".formatted(fabio.id()))).andExpect(status().isBadRequest());
        mvc.perform(auth(post("/api/ranking/reactions"), eva.token())
                .content("{\"toUserId\":%d,\"emoji\":\"🔥\"}".formatted(eva.id()))).andExpect(status().isBadRequest());

        JsonNode after = json(mvc.perform(auth(post("/api/ranking/reactions"), eva.token())
                .content("{\"toUserId\":%d,\"emoji\":\"🔥\"}".formatted(fabio.id()))).andExpect(status().isOk()).andReturn());
        JsonNode item = itemOf(after, fabio.id());
        assertThat(item.get("counts").get("🔥").asLong()).isEqualTo(1);
        assertThat(item.get("mine").get(0).asText()).isEqualTo("🔥");

        mvc.perform(auth(post("/api/ranking/reactions"), eva.token())
                .content("{\"toUserId\":%d,\"emoji\":\"👏\"}".formatted(fabio.id()))).andExpect(status().isOk());
        JsonNode notes = unread(fabio);
        assertThat(notes).hasSize(1);
        assertThat(notes.get(0).get("message").asText()).isEqualTo("🔥 Eva Reage reagiu ao seu desempenho no ranking!");

        // Tocar de novo tira
        after = json(mvc.perform(auth(post("/api/ranking/reactions"), eva.token())
                .content("{\"toUserId\":%d,\"emoji\":\"🔥\"}".formatted(fabio.id()))).andExpect(status().isOk()).andReturn());
        assertThat(itemOf(after, fabio.id()).get("counts").has("🔥")).isFalse();
        assertThat(itemOf(after, fabio.id()).get("counts").get("👏").asLong()).isEqualTo(1);
    }

    @Test
    void profileShowsNumbersButNeverWhatWasStudied() throws Exception {
        Account gil = register("Gil Perfil");
        Account viewer = register("Hugo Olha");
        long goal = createGoal(gil);
        log(gil, goal, TODAY, 45, 0, 0, "Tópico secreto");

        MvcResult result = mvc.perform(auth(get("/api/ranking/users/" + gil.id() + "/profile"), viewer.token()))
                .andExpect(status().isOk()).andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).doesNotContain("Tópico secreto").doesNotContain("Meta Pacote");
        JsonNode profile = objectMapper.readTree(body);
        assertThat(profile.get("name").asText()).isEqualTo("Gil Perfil");
        assertThat(profile.get("isCurrentUser").asBoolean()).isFalse();
        assertThat(profile.get("weekMinutes").asLong()).isEqualTo(45);
        assertThat(profile.get("totalMinutes").asLong()).isEqualTo(45);
        assertThat(profile.get("currentStreak").asInt()).isEqualTo(1);
        assertThat(profile.get("weekPosition").asInt()).isPositive();
        assertThat(profile.get("achievements")).isNotEmpty();

        mvc.perform(auth(get("/api/ranking/users/999999/profile"), viewer.token())).andExpect(status().isNotFound());
        mvc.perform(get("/api/ranking/users/" + gil.id() + "/profile")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ revisoes

    @Test
    void reviewsAreScheduledAt1_7And30Days() throws Exception {
        Account ines = register("Ines Revisa");
        Account other = register("Outro Revisa");
        long goal = createGoal(ines);
        long logId = log(ines, goal, TODAY.minusDays(1), 30, 0, 0, "Equações");

        mvc.perform(auth(post("/api/reviews/from-log/" + logId), other.token())).andExpect(status().isNotFound());
        JsonNode reviews = json(mvc.perform(auth(post("/api/reviews/from-log/" + logId), ines.token()))
                .andExpect(status().isOk()).andReturn());
        // Estudou ontem: a de 1 dia vence hoje; 7 e 30 dias ficam para depois
        assertThat(reviews.get("due")).hasSize(1);
        assertThat(reviews.get("due").get(0).get("topic").asText()).isEqualTo("Equações");
        assertThat(reviews.get("due").get(0).get("intervalDays").asInt()).isEqualTo(1);
        assertThat(reviews.get("upcoming")).hasSize(2);
        assertThat(reviews.get("upcoming").get(1).get("dueDate").asText()).isEqualTo(TODAY.plusDays(29).toString());

        // Agendar de novo nao duplica
        mvc.perform(auth(post("/api/reviews/from-log/" + logId), ines.token())).andExpect(status().isOk());
        long dueId = reviews.get("due").get(0).get("id").asLong();
        mvc.perform(auth(post("/api/reviews/" + dueId + "/done"), other.token())).andExpect(status().isNotFound());
        JsonNode done = json(mvc.perform(auth(post("/api/reviews/" + dueId + "/done"), ines.token()))
                .andExpect(status().isOk()).andReturn());
        assertThat(done.get("due")).isEmpty();
        assertThat(done.get("upcoming")).hasSize(2);
    }

    // ------------------------------------------------------------------ simulados, backup e graficos

    @Test
    void mockExamsCrudBackupAndCharts() throws Exception {
        Account joao = register("Joao Simulado");
        mvc.perform(auth(post("/api/mock-exams"), joao.token()).content(
                        "{\"title\":\"ENEM\",\"examDate\":\"%s\",\"totalQuestions\":10,\"correctAnswers\":11}".formatted(TODAY)))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(post("/api/mock-exams"), joao.token()).content(
                        "{\"title\":\"ENEM\",\"examDate\":\"%s\",\"totalQuestions\":10,\"correctAnswers\":5}".formatted(TODAY.plusDays(1))))
                .andExpect(status().isBadRequest());

        JsonNode exam = json(mvc.perform(auth(post("/api/mock-exams"), joao.token()).content(
                        "{\"title\":\"Simulado 1\",\"examDate\":\"%s\",\"totalQuestions\":90,\"correctAnswers\":61,\"durationMinutes\":270}"
                                .formatted(TODAY.minusDays(3))))
                .andExpect(status().isCreated()).andReturn());
        assertThat(exam.get("percentage").asDouble()).isEqualTo(67.8);
        long id = exam.get("id").asLong();
        mvc.perform(auth(put("/api/mock-exams/" + id), joao.token()).content(
                        "{\"title\":\"Simulado 1\",\"examDate\":\"%s\",\"totalQuestions\":90,\"correctAnswers\":70}".formatted(TODAY.minusDays(3))))
                .andExpect(status().isOk());

        Account other = register("Outro Simulado");
        mvc.perform(auth(delete("/api/mock-exams/" + id), other.token())).andExpect(status().isNotFound());
        assertThat(json(mvc.perform(auth(get("/api/mock-exams"), other.token())).andReturn())).isEmpty();

        // O backup leva os simulados e a restauracao traz de volta
        long goal = createGoal(joao);
        log(joao, goal, TODAY, 60, 20, 15, "Revisão");
        String backup = mvc.perform(auth(get("/api/export?format=json"), joao.token())).andReturn()
                .getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(objectMapper.readTree(backup).get("mockExams").get(0).get("correctAnswers").asInt()).isEqualTo(70);
        mvc.perform(auth(delete("/api/mock-exams/" + id), joao.token())).andExpect(status().isNoContent());
        mvc.perform(auth(post("/api/import?replace=true"), joao.token()).content(backup)).andExpect(status().isOk());
        JsonNode restored = json(mvc.perform(auth(get("/api/mock-exams"), joao.token())).andReturn());
        assertThat(restored).hasSize(1);
        assertThat(restored.get(0).get("title").asText()).isEqualTo("Simulado 1");

        JsonNode overview = json(mvc.perform(auth(get("/api/stats/overview?weeks=4"), joao.token()))
                .andExpect(status().isOk()).andReturn());
        assertThat(overview.get("weeks")).hasSize(4);
        JsonNode thisWeek = overview.get("weeks").get(3);
        assertThat(thisWeek.get("minutes").asLong()).isEqualTo(60);
        assertThat(thisWeek.get("accuracy").asDouble()).isEqualTo(75.0);
        assertThat(overview.get("weeks").get(0).get("accuracy").isNull()).isTrue();
        assertThat(overview.get("categories").get(0).get("category").asText()).isEqualTo("Cat Pacote");
        mvc.perform(auth(get("/api/stats/overview?weeks=0"), joao.token())).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ apoio

    private JsonNode findChallenge(JsonNode week, String title) {
        for (JsonNode item : week.get("items")) {
            if (item.get("title").asText().equals(title)) return item;
        }
        return null;
    }

    private static JsonNode itemOf(JsonNode reactions, long userId) {
        for (JsonNode item : reactions.get("items")) {
            if (item.get("userId").asLong() == userId) return item;
        }
        return null;
    }

    private long createGoal(Account a) throws Exception {
        return json(mvc.perform(auth(post("/api/goals"), a.token()).content(
                        "{\"title\":\"Meta Pacote\",\"category\":\"Cat Pacote\",\"metricType\":\"HORAS\",\"targetValue\":1000}"))
                .andExpect(status().isCreated()).andReturn()).get("id").asLong();
    }

    private long log(Account a, long goalId, LocalDate date, int minutes, int questions, int right, String topic) throws Exception {
        return json(mvc.perform(auth(post("/api/study-logs"), a.token()).content(
                        "{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":%d,\"topic\":\"%s\",\"questionsDone\":%d,\"questionsRight\":%d}"
                                .formatted(goalId, date, minutes, topic, questions, right)))
                .andExpect(status().isCreated()).andReturn()).get("studyLog").get("id").asLong();
    }

    private JsonNode unread(Account a) throws Exception {
        return json(mvc.perform(auth(get("/api/notifications/unread"), a.token())).andExpect(status().isOk()).andReturn());
    }

    private Account register(String name) throws Exception {
        String email = "pacote-" + UUID.randomUUID() + "@example.com";
        JsonNode body = json(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, PASSWORD)))
                .andExpect(status().isCreated()).andReturn());
        return new Account(body.get("token").asText(), body.get("user").get("id").asLong());
    }

    private String adminToken() throws Exception {
        String credentials = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ADMIN_EMAIL, PASSWORD);
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andReturn();
        if (login.getResponse().getStatus() != 200) {
            login = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Admin\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(ADMIN_EMAIL, PASSWORD)))
                    .andExpect(status().isCreated()).andReturn();
        }
        return json(login).get("token").asText();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }
}
