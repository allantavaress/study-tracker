package com.studytracker.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytracker.service.MailService;

/** "Esqueci minha senha": link por e-mail (envio simulado), uso unico, sem revelar se a conta existe. */
@SpringBootTest
@ActiveProfiles("test")
class PasswordResetIntegrationTest {

    private static final Pattern TOKEN = Pattern.compile("redefinir-senha\\?token=([A-Za-z0-9_-]+)");

    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper objectMapper;
    @MockBean MailService mailService;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(mailService.isEnabled()).thenReturn(true);
        clearInvocations(mailService);
    }

    private void forgot(String email) throws Exception {
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\"}".formatted(email)))
                .andExpect(status().isNoContent());
    }

    private int reset(String token, String password) throws Exception {
        return mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(token, password)))
                .andReturn().getResponse().getStatus();
    }

    private int login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void emailLinkResetsThePasswordOnlyOnce() throws Exception {
        String config = mvc.perform(get("/api/auth/config")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(objectMapper.readTree(config).get("passwordResetEnabled").asBoolean()).isTrue();

        String email = "reset-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Lia Reset\",\"email\":\"%s\",\"password\":\"senha-antiga-1\"}".formatted(email)))
                .andExpect(status().isCreated());

        // E-mail sem conta: mesma resposta, nenhum envio
        forgot("ninguem-" + UUID.randomUUID() + "@example.com");
        verify(mailService, never()).sendAsync(anyString(), anyString(), anyString());

        forgot(email.toUpperCase());
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendAsync(eq(email), anyString(), html.capture());
        assertThat(html.getValue()).contains("Lia");
        Matcher m = TOKEN.matcher(html.getValue());
        assertThat(m.find()).isTrue();
        String token = m.group(1);

        // Pedido repetido logo em seguida nao manda outro e-mail
        forgot(email);
        verify(mailService).sendAsync(eq(email), anyString(), anyString());

        assertThat(reset("token-invalido", "nova-senha-123")).isEqualTo(400);
        assertThat(reset(token, "curta")).isEqualTo(400);
        assertThat(reset(token, "nova-senha-123")).isEqualTo(204);
        assertThat(login(email, "senha-antiga-1")).isEqualTo(401);
        assertThat(login(email, "nova-senha-123")).isEqualTo(200);

        // Uso unico
        assertThat(reset(token, "outra-senha-456")).isEqualTo(400);
    }
}
