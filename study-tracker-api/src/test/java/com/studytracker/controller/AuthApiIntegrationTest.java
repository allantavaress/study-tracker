package com.studytracker.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;

/** Cadastro, login, protecao das rotas e isolamento dos dados entre usuarios, com tokens reais. */
@SpringBootTest
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;
    @Autowired JwtEncoder jwtEncoder;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static String registerJson(String name, String email, String password) {
        return "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, password);
    }

    private static String loginJson(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }

    /** Cadastra um usuario e devolve o token. */
    private String register(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Pessoa Teste", email, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    @Test
    void registerThenUseTheTokenAndLoginAgain() throws Exception {
        mvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationEnabled").value(true));

        String email = uniqueEmail();
        MvcResult registered = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("  Ana Souza ", email.toUpperCase(), "senha-forte-123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.user.name").value("Ana Souza"))
                .andExpect(jsonPath("$.user.email").value(email)) // normalizado em minusculas
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();
        String token = objectMapper.readTree(registered.getResponse().getContentAsString()).get("token").asText();

        // Conta nova ja nasce com estatisticas zeradas e acesso as rotas protegidas
        mvc.perform(withToken(get("/api/dashboard"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(0))
                .andExpect(jsonPath("$.activeGoals.length()").value(0));
        mvc.perform(withToken(get("/api/auth/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        // Login (e-mail sem diferenciar maiusculas)
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(" " + email.toUpperCase() + " ", "senha-forte-123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email));
    }

    @Test
    void protectedRoutesRejectMissingInvalidAndExpiredTokens() throws Exception {
        mvc.perform(get("/api/goals"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(withToken(get("/api/dashboard"), "nao-e-um-jwt")).andExpect(status().isUnauthorized());

        // Token valido com uma letra trocada na assinatura
        String token = register(uniqueEmail(), "senha-forte-123");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        mvc.perform(withToken(get("/api/dashboard"), tampered)).andExpect(status().isUnauthorized());

        // Token expirado, assinado com a chave correta
        Instant past = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1").issuedAt(past).expiresAt(past.plus(1, ChronoUnit.HOURS)).build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(withToken(get("/api/dashboard"), expired)).andExpect(status().isUnauthorized());

        // Swagger e health check continuam publicos; os outros endpoints do actuator nao existem
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationValidationAndDuplicateEmail() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Ana", "nao-e-email", "curta")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        String email = uniqueEmail();
        register(email, "senha-forte-123");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Outra", email.toUpperCase(), "outra-senha-456")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Já existe uma conta com este e-mail."));
    }

    @Test
    void wrongPasswordAndUnknownEmailGetTheSameGenericError() throws Exception {
        String email = uniqueEmail();
        register(email, "senha-forte-123");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "senha-errada-999")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(uniqueEmail(), "qualquer-senha")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));

        // O usuario padrao do seed nao tem senha e nao consegue entrar
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("estudante@studytracker.local", "qualquer-senha")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tooManyFailedLoginsBlockFurtherAttempts() throws Exception {
        String email = uniqueEmail();
        register(email, "senha-forte-123");

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, "senha-errada-" + i)))
                    .andExpect(status().isUnauthorized());
        }
        // Bloqueado, mesmo com a senha correta
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, "senha-forte-123")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void usersOnlySeeTheirOwnData() throws Exception {
        String alice = register(uniqueEmail(), "senha-da-alice-1");
        String bob = register(uniqueEmail(), "senha-do-bob-22");

        MvcResult created = mvc.perform(withToken(post("/api/goals"), alice).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Meta da Alice\",\"category\":\"Cat\",\"metricType\":\"HORAS\",\"targetValue\":10}"))
                .andExpect(status().isCreated())
                .andReturn();
        long goalId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        String today = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();
        mvc.perform(withToken(post("/api/study-logs"), alice).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":60,\"topic\":\"X\"}"
                                .formatted(goalId, today)))
                .andExpect(status().isCreated());

        // Bob nao ve, nao altera e nao registra estudo na meta da Alice
        mvc.perform(withToken(get("/api/goals"), bob)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(withToken(get("/api/goals/" + goalId), bob)).andExpect(status().isNotFound());
        mvc.perform(withToken(delete("/api/goals/" + goalId), bob)).andExpect(status().isNotFound());
        mvc.perform(withToken(get("/api/study-logs"), bob)).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(withToken(post("/api/study-logs"), bob).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":%d,\"studyDate\":\"%s\",\"durationMinutes\":60,\"topic\":\"X\"}"
                                .formatted(goalId, today)))
                .andExpect(status().isNotFound());
        mvc.perform(withToken(get("/api/dashboard"), bob))
                .andExpect(jsonPath("$.studiedMinutesToday").value(0))
                .andExpect(jsonPath("$.recentLogs.length()").value(0));

        // Alice continua vendo tudo
        mvc.perform(withToken(get("/api/goals"), alice)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(withToken(get("/api/dashboard"), alice)).andExpect(jsonPath("$.studiedMinutesToday").value(60));
    }
}
