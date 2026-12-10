package com.studytracker.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.studytracker.entity.User;
import com.studytracker.repository.UserRepository;

/** Com REGISTRATION_ENABLED=false o cadastro fecha, mas quem ja tem conta continua entrando. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.registration.enabled=false")
class RegistrationClosedIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void registrationIsClosedButExistingUsersCanLogIn() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        mvc.perform(get("/api/auth/config")).andExpect(jsonPath("$.registrationEnabled").value(false));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"novo@example.com\",\"password\":\"senha-forte-123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("O cadastro de novas contas está desativado."));

        String email = "dono-" + UUID.randomUUID() + "@example.com";
        User owner = new User();
        owner.setName("Dono");
        owner.setEmail(email);
        owner.setPasswordHash(passwordEncoder.encode("senha-do-dono-1"));
        userRepository.save(owner);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"senha-do-dono-1\"}".formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
