package com.studytracker.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;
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

/** GET /api/ranking: periodo, zeros, conta de sistema, privacidade e erros. */
@SpringBootTest
@ActiveProfiles("test")
class RankingIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate MONDAY = TODAY.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private record Account(String token, long id, String name) {
    }

    private Account register(String name) throws Exception {
        String email = "ranking-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"senha-forte-123\"}".formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return new Account(body.get("token").asText(), body.get("user").get("id").asLong(), name);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private long goal(Account a) throws Exception {
        MvcResult result = mvc.perform(auth(post("/api/goals"), a.token()).content(
                        "{\"title\":\"Meta secreta\",\"category\":\"Cat\",\"metricType\":\"HORAS\",\"targetValue\":1000}"))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void log(Account a, long goalId, LocalDate date, int minutes) throws Exception {
        mvc.perform(auth(post("/api/study-logs"), a.token()).content(
                        "{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":%d,\"topic\":\"Topico secreto\",\"questionsDone\":0,\"questionsRight\":0}"
                                .formatted(goalId, date, minutes)))
                .andExpect(status().isCreated());
    }

    private JsonNode ranking(Account a, String period) throws Exception {
        var request = auth(get("/api/ranking"), a.token());
        if (period != null) request.param("period", period);
        String body = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("@").doesNotContain("Meta secreta").doesNotContain("Topico secreto");
        return objectMapper.readTree(body);
    }

    private static Map<Long, JsonNode> byUser(JsonNode response) {
        Map<Long, JsonNode> map = new HashMap<>();
        response.get("entries").forEach(e -> map.put(e.get("userId").asLong(), e));
        return map;
    }

    @Test
    void weekCountsOnlyThisWeekAndKeepsUsersWithZero() throws Exception {
        Account ana = register("Ana Ranking");
        Account beto = register("Beto Ranking");
        Account caio = register("Caio Ranking");
        long g = goal(ana);
        log(ana, g, MONDAY, 60);                 // limite inicial: segunda 00:00 entra
        log(ana, g, MONDAY.minusDays(1), 500);   // domingo anterior: fora da semana
        long gb = goal(beto);
        log(beto, gb, MONDAY, 30);

        JsonNode week = ranking(ana, null);
        assertThat(week.get("period").asText()).isEqualTo("WEEK");
        assertThat(week.get("from").asText()).isEqualTo(MONDAY.toString());
        assertThat(week.get("to").asText()).isEqualTo(MONDAY.plusDays(6).toString());

        Map<Long, JsonNode> entries = byUser(week);
        assertThat(entries.get(ana.id()).get("minutes").asLong()).isEqualTo(60);
        assertThat(entries.get(ana.id()).get("isCurrentUser").asBoolean()).isTrue();
        assertThat(entries.get(beto.id()).get("minutes").asLong()).isEqualTo(30);
        assertThat(entries.get(caio.id()).get("minutes").asLong()).isZero();
        assertThat(entries.get(caio.id()).get("isCurrentUser").asBoolean()).isFalse();
        assertThat(entries.get(ana.id()).get("position").asInt())
                .isLessThan(entries.get(beto.id()).get("position").asInt());
        assertThat(week.get("me").get("minutes").asLong()).isEqualTo(60);

        // A conta de sistema nunca aparece
        week.get("entries").forEach(e -> assertThat(e.get("name").asText()).isNotEqualTo("Estudante"));

        JsonNode all = ranking(ana, "ALL");
        assertThat(byUser(all).get(ana.id()).get("minutes").asLong()).isEqualTo(560);
        assertThat(all.get("from").isNull()).isTrue();
    }

    @Test
    void onlyAllowedFieldsPerEntry() throws Exception {
        Account ana = register("Dora Ranking");
        JsonNode entry = byUser(ranking(ana, "MONTH")).get(ana.id());
        var names = new java.util.ArrayList<String>();
        entry.fieldNames().forEachRemaining(names::add);
        assertThat(names).containsExactlyInAnyOrder("position", "userId", "name", "minutes", "currentStreak",
                "isCurrentUser", "title", "positionChange");
    }

    @Test
    void invalidPeriodIs400AndNoTokenIs401() throws Exception {
        Account ana = register("Eva Ranking");
        mvc.perform(auth(get("/api/ranking"), ana.token()).param("period", "YEAR"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/ranking")).andExpect(status().isUnauthorized());
    }
}
