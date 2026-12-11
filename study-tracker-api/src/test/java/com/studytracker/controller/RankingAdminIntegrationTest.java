package com.studytracker.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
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

/** Gestao do ranking pelo admin (app.admin.emails no perfil de teste): participantes e titulos. */
@SpringBootTest
@ActiveProfiles("test")
class RankingAdminIntegrationTest {

    private static final String ADMIN_EMAIL = "admin-ranking@example.com";
    private static final String PASSWORD = "senha-forte-123";

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    MockMvc mvc;
    String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        adminToken = adminToken();
    }

    @AfterEach
    void clearTitles() throws Exception {
        mvc.perform(auth(put("/api/admin/ranking/titles"), adminToken).content("{}")).andExpect(status().isOk());
    }

    private record Account(String token, long id) {
    }

    /** O admin e uma conta comum cujo e-mail esta em ADMIN_EMAILS; criada uma vez por contexto. */
    private String adminToken() throws Exception {
        String credentials = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ADMIN_EMAIL, PASSWORD);
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andReturn();
        if (login.getResponse().getStatus() != 200) {
            login = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Admin\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(ADMIN_EMAIL, PASSWORD)))
                    .andExpect(status().isCreated())
                    .andReturn();
        }
        return json(login).get("token").asText();
    }

    private Account register(String name) throws Exception {
        String email = "rank-admin-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = json(result);
        return new Account(body.get("token").asText(), body.get("user").get("id").asLong());
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode ranking(String token) throws Exception {
        return json(mvc.perform(auth(get("/api/ranking"), token)).andExpect(status().isOk()).andReturn());
    }

    private static JsonNode entryOf(JsonNode ranking, long userId) {
        for (JsonNode e : ranking.get("entries")) {
            if (e.get("userId").asLong() == userId) return e;
        }
        return null;
    }

    @Test
    void onlyTheAdminManagesTheRanking() throws Exception {
        Account bia = register("Bia Comum");

        JsonNode me = json(mvc.perform(auth(get("/api/auth/me"), bia.token())).andReturn());
        assertThat(me.get("admin").asBoolean()).isFalse();
        JsonNode adminMe = json(mvc.perform(auth(get("/api/auth/me"), adminToken)).andReturn());
        assertThat(adminMe.get("admin").asBoolean()).isTrue();

        mvc.perform(auth(get("/api/admin/ranking"), bia.token())).andExpect(status().isForbidden());
        mvc.perform(auth(put("/api/admin/ranking/titles"), bia.token()).content("{\"firstTitle\":\"Hack\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(auth(put("/api/admin/ranking/members/" + bia.id()), bia.token()).content("{\"inRanking\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/ranking")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminRemovesAndPutsBackAParticipant() throws Exception {
        Account caio = register("Caio Removido");
        assertThat(entryOf(ranking(adminToken), caio.id())).isNotNull();

        JsonNode panel = json(mvc.perform(auth(put("/api/admin/ranking/members/" + caio.id()), adminToken)
                .content("{\"inRanking\":false}")).andExpect(status().isOk()).andReturn());
        boolean found = false;
        for (JsonNode m : panel.get("members")) {
            if (m.get("id").asLong() == caio.id()) {
                found = true;
                assertThat(m.get("inRanking").asBoolean()).isFalse();
            }
            assertThat(m.get("email").asText()).isNotEqualTo("estudante@studytracker.local");
        }
        assertThat(found).isTrue();

        // Fora do placar de todos, inclusive do proprio; a conta continua funcionando
        assertThat(entryOf(ranking(adminToken), caio.id())).isNull();
        JsonNode own = ranking(caio.token());
        assertThat(entryOf(own, caio.id())).isNull();
        assertThat(own.get("me").isNull()).isTrue();
        mvc.perform(auth(get("/api/goals"), caio.token())).andExpect(status().isOk());

        mvc.perform(auth(put("/api/admin/ranking/members/" + caio.id()), adminToken).content("{\"inRanking\":true}"))
                .andExpect(status().isOk());
        assertThat(entryOf(ranking(adminToken), caio.id())).isNotNull();

        mvc.perform(auth(put("/api/admin/ranking/members/999999"), adminToken).content("{\"inRanking\":true}"))
                .andExpect(status().isNotFound());
        mvc.perform(auth(put("/api/admin/ranking/members/" + caio.id()), adminToken).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminGivesATemporaryPasswordThatMustBeChanged() throws Exception {
        String email = "esqueceu-" + UUID.randomUUID() + "@example.com";
        JsonNode created = json(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Esquecido\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isCreated()).andReturn());
        long id = created.get("user").get("id").asLong();
        assertThat(created.get("user").get("mustChangePassword").asBoolean()).isFalse();

        mvc.perform(auth(post("/api/admin/users/" + id + "/reset-password"), created.get("token").asText()))
                .andExpect(status().isForbidden());
        JsonNode adminMe = json(mvc.perform(auth(get("/api/auth/me"), adminToken)).andReturn());
        mvc.perform(auth(post("/api/admin/users/" + adminMe.get("id").asLong() + "/reset-password"), adminToken))
                .andExpect(status().isBadRequest());

        JsonNode reset = json(mvc.perform(auth(post("/api/admin/users/" + id + "/reset-password"), adminToken))
                .andExpect(status().isOk()).andReturn());
        String temp = reset.get("temporaryPassword").asText();
        assertThat(temp).hasSize(10).doesNotContainAnyWhitespaces();

        // A senha antiga deixa de valer; a provisoria entra e pede troca
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
        JsonNode login = json(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, temp)))
                .andExpect(status().isOk()).andReturn());
        assertThat(login.get("user").get("mustChangePassword").asBoolean()).isTrue();
        String token = login.get("token").asText();

        mvc.perform(auth(put("/api/auth/password"), token)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"nova-senha-456\"}".formatted(temp)))
                .andExpect(status().isNoContent());
        JsonNode me = json(mvc.perform(auth(get("/api/auth/me"), token)).andReturn());
        assertThat(me.get("mustChangePassword").asBoolean()).isFalse();

        mvc.perform(auth(post("/api/admin/users/999999/reset-password"), adminToken)).andExpect(status().isNotFound());
    }

    @Test
    void titlesFollowFirstAndLastPlaceLive() throws Exception {
        Account leader = register("Lider Titulo");
        MvcResult goal = mvc.perform(auth(post("/api/goals"), leader.token()).content(
                        "{\"title\":\"Meta\",\"category\":\"Cat\",\"metricType\":\"HORAS\",\"targetValue\":1000}"))
                .andExpect(status().isCreated()).andReturn();
        mvc.perform(auth(post("/api/study-logs"), leader.token()).content(
                        "{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":100000,\"topic\":\"T\",\"questionsDone\":0,\"questionsRight\":0}"
                                .formatted(json(goal).get("id").asLong(), LocalDate.now(ZoneId.of("America/Sao_Paulo")))))
                .andExpect(status().isCreated());

        JsonNode panel = json(mvc.perform(auth(put("/api/admin/ranking/titles"), adminToken)
                        .content("{\"firstTitle\":\"  Rei   do Estudo \",\"lastTitle\":\"Lanterna\"}"))
                .andExpect(status().isOk()).andReturn());
        assertThat(panel.get("firstTitle").asText()).isEqualTo("Rei do Estudo");

        JsonNode week = ranking(leader.token());
        assertThat(entryOf(week, leader.id()).get("position").asInt()).isEqualTo(1);
        assertThat(entryOf(week, leader.id()).get("title").asText()).isEqualTo("Rei do Estudo");
        int lastPosition = week.get("entries").get(week.get("entries").size() - 1).get("position").asInt();
        for (JsonNode e : week.get("entries")) {
            String expected = e.get("position").asInt() == 1 ? "Rei do Estudo"
                    : e.get("position").asInt() == lastPosition ? "Lanterna" : null;
            assertThat(e.get("title").isNull() ? null : e.get("title").asText()).isEqualTo(expected);
        }

        mvc.perform(auth(put("/api/admin/ranking/titles"), adminToken).content("{\"firstTitle\":\"%s\"}".formatted("x".repeat(41))))
                .andExpect(status().isBadRequest());
    }
}
