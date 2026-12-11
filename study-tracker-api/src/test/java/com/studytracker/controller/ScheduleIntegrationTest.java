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
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** /api/schedule: cronograma opcional, modos SEMANAL e SEQUENCIAL. */
@SpringBootTest
@ActiveProfiles("test")
class ScheduleIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final int TODAY_DOW = TODAY.getDayOfWeek().getValue();

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;

    MockMvc mvc;
    String token;

    @BeforeEach
    void setUp() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        token = register();
    }

    private String register() throws Exception {
        String email = "schedule-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cronograma\",\"email\":\"%s\",\"password\":\"senha-forte-123\"}".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request) {
        return auth(request, token);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode call(MockHttpServletRequestBuilder request, ResultMatcher expected) throws Exception {
        String body = mvc.perform(request).andExpect(expected).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return body.isEmpty() ? null : objectMapper.readTree(body);
    }

    private long goal(String title, String category) throws Exception {
        return call(auth(post("/api/goals")).content(
                "{\"title\":\"%s\",\"category\":\"%s\",\"metricType\":\"HORAS\",\"targetValue\":1000}".formatted(title, category)),
                status().isCreated()).get("id").asLong();
    }

    private JsonNode log(long goalId, LocalDate date) throws Exception {
        return call(auth(post("/api/study-logs")).content(
                "{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":30,\"topic\":\"Aula\",\"questionsDone\":0,\"questionsRight\":0}"
                        .formatted(goalId, date)), status().isCreated());
    }

    private JsonNode save(String json) throws Exception {
        return call(auth(put("/api/schedule")).content(json), status().isOk());
    }

    private JsonNode schedule() throws Exception {
        return call(auth(get("/api/schedule")), status().isOk());
    }

    @Test
    void semCronogramaRetorna204() throws Exception {
        assertThat(call(auth(get("/api/schedule")), status().isNoContent())).isNull();
    }

    @Test
    void semanalMostraASemanaEMarcaOQueFoiEstudadoNoDia() throws Exception {
        long mat = goal("Funções", "Matemática");
        int otherDow = TODAY_DOW == 1 ? 2 : 1;
        JsonNode saved = save("""
                {"mode":"SEMANAL","items":[
                  {"subject":"Português","dayOfWeek":%d},
                  {"subject":"Matemática","goalId":%d,"dayOfWeek":%d}
                ]}""".formatted(otherDow, mat, TODAY_DOW));

        assertThat(saved.get("mode").asText()).isEqualTo("SEMANAL");
        assertThat(saved.get("week")).hasSize(7);
        assertThat(saved.get("currentPosition").isNull()).isTrue();
        assertThat(saved.get("todayItems")).hasSize(1);
        assertThat(saved.get("todayItems").get(0).get("subject").asText()).isEqualTo("Matemática");
        assertThat(saved.get("todayItems").get(0).get("done").asBoolean()).isFalse();

        log(mat, TODAY);
        JsonNode after = schedule();
        assertThat(after.get("todayItems").get(0).get("done").asBoolean()).isTrue();
        JsonNode day = after.get("week").get(TODAY_DOW - 1);
        assertThat(day.get("date").asText()).isEqualTo(TODAY.toString());
        assertThat(day.get("entries").get(0).get("done").asBoolean()).isTrue();
    }

    @Test
    void semanalExigeDiaDaSemana() throws Exception {
        JsonNode error = call(auth(put("/api/schedule")).content(
                "{\"mode\":\"SEMANAL\",\"items\":[{\"subject\":\"Português\"}]}"), status().isBadRequest());
        assertThat(error.get("message").asText()).contains("dia da semana");
        call(auth(put("/api/schedule")).content("{\"mode\":\"SEQUENCIAL\",\"items\":[]}"), status().isBadRequest());
    }

    @Test
    void sequencialSoAndaQuandoEstudaAMateriaDaVez() throws Exception {
        long mat = goal("Funções", "Matemática");
        long port = goal("Gramática", "Portugues");
        JsonNode saved = save("""
                {"mode":"SEQUENCIAL","items":[
                  {"subject":"Matemática","dayOfWeek":3},
                  {"subject":"Português"},
                  {"subject":"Física"}
                ]}""");
        assertThat(saved.get("currentPosition").asInt()).isZero();
        assertThat(saved.get("items").get(0).get("dayOfWeek").isNull()).isTrue(); // ignorado no sequencial
        assertThat(saved.get("week")).isEmpty();

        // Estudar outra materia nao mexe na fila
        JsonNode created = log(port, TODAY);
        assertThat(created.get("encouragementMessage").asText()).doesNotContain("cronograma");
        assertThat(schedule().get("currentPosition").asInt()).isZero();

        // Estudar a da vez (casando pela categoria, sem acento) avanca e avisa a proxima
        created = log(mat, TODAY.minusDays(1));
        assertThat(created.get("encouragementMessage").asText()).contains("Próxima matéria do cronograma: Português.");
        JsonNode now = schedule();
        assertThat(now.get("currentPosition").asInt()).isEqualTo(1);
        assertThat(now.get("todayItems").get(0).get("subject").asText()).isEqualTo("Português");

        log(port, TODAY);
        assertThat(schedule().get("currentPosition").asInt()).isEqualTo(2);

        // Pular Fisica fecha a volta
        JsonNode advanced = call(auth(post("/api/schedule/advance")), status().isOk());
        assertThat(advanced.get("currentPosition").asInt()).isZero();
        assertThat(advanced.get("completedCycles").asInt()).isEqualTo(1);

        // Voltar desfaz
        JsonNode back = call(auth(post("/api/schedule/back")), status().isOk());
        assertThat(back.get("currentPosition").asInt()).isEqualTo(2);
        assertThat(back.get("completedCycles").asInt()).isZero();
        call(auth(post("/api/schedule/back")), status().isOk());
        call(auth(post("/api/schedule/back")), status().isOk());
        call(auth(post("/api/schedule/back")), status().isBadRequest());
    }

    @Test
    void editarMantemAMateriaDaVezETrocarDeModoReinicia() throws Exception {
        save("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"A\"},{\"subject\":\"B\"},{\"subject\":\"C\"}]}");
        call(auth(post("/api/schedule/advance")), status().isOk());
        call(auth(post("/api/schedule/advance")), status().isOk());

        JsonNode edited = save("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"A\"},{\"subject\":\"B\"},{\"subject\":\"C\"},{\"subject\":\"D\"}]}");
        assertThat(edited.get("currentPosition").asInt()).isEqualTo(2);
        assertThat(edited.get("items")).hasSize(4);

        JsonNode shrunk = save("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"A\"}]}");
        assertThat(shrunk.get("currentPosition").asInt()).isZero();

        JsonNode semanal = save("{\"mode\":\"SEMANAL\",\"items\":[{\"subject\":\"A\",\"dayOfWeek\":5},{\"subject\":\"B\",\"dayOfWeek\":1}]}");
        assertThat(semanal.get("items").get(0).get("subject").asText()).isEqualTo("B"); // ordenado por dia
        call(auth(post("/api/schedule/advance")), status().isBadRequest());
    }

    @Test
    void excluirCronogramaEMetaDeOutroUsuario() throws Exception {
        String other = register();
        long othersGoal = call(auth(post("/api/goals"), other).content(
                "{\"title\":\"X\",\"category\":\"Y\",\"metricType\":\"HORAS\",\"targetValue\":1}"), status().isCreated())
                .get("id").asLong();
        call(auth(put("/api/schedule")).content(
                "{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"X\",\"goalId\":%d}]}".formatted(othersGoal)),
                status().isNotFound());

        save("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"X\"}]}");
        call(auth(get("/api/schedule"), other), status().isNoContent()); // cada um ve so o seu
        call(auth(delete("/api/schedule")), status().isNoContent());
        call(auth(get("/api/schedule")), status().isNoContent());
        call(auth(post("/api/schedule/advance")), status().isNotFound());
    }

    @Test
    void excluirAMetaMantemAMateriaNoCronograma() throws Exception {
        long mat = goal("Funções", "Matemática");
        save("{\"mode\":\"SEQUENCIAL\",\"items\":[{\"subject\":\"Matemática\",\"goalId\":%d}]}".formatted(mat));
        call(auth(delete("/api/goals/" + mat)), status().isNoContent());
        JsonNode after = schedule();
        assertThat(after.get("items").get(0).get("subject").asText()).isEqualTo("Matemática");
        assertThat(after.get("items").get(0).get("goalId").isNull()).isTrue();
    }
}
