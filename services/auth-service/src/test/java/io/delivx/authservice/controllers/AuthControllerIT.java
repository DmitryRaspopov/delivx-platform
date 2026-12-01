package io.delivx.authservice.controllers;

import com.jayway.jsonpath.JsonPath;
import io.delivx.authservice.AbstractIntegrationTest;
import io.delivx.authservice.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthControllerIT extends AbstractIntegrationTest {

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterLoginAndAccessCurrentUserProfile() throws Exception {
        String registerPayload = """
                {
                    "email": "DMITRY@DelivX.io",
                    "password": "secretPassword"
                }
                """;

        // 1. Регистрация -> 201 Created + JWT
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String responseBody = registerResult.getResponse().getContentAsString();
        String registerToken = JsonPath.read(responseBody, "$.accessToken");
        assertThat(registerToken).isNotBlank();

        // 2. Доступ к защищённому /api/v1/users/me с полученным Bearer-токеном
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + registerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("dmitry@delivx.io"));

        // 3. Повторный вход через /api/v1/auth/login
        String loginPayload = """
                {
                    "email": "dmitry@delivx.io",
                    "password": "secretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
        String invalidPayload = """
                {
                    "email": "  DMITRY@DelivX.io  ",
                    "password": "secretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").isNotEmpty());
    }

    @Test
    void shouldRejectDuplicateEmailCaseInsensitively() throws Exception {
        String firstPayload = """
                {
                    "email": "dmitry@delivx.io",
                    "password": "secretPassword"
                }
                """;
        String duplicatePayload = """
                {
                    "email": "DMITRY@DELIVX.IO",
                    "password": "anotherSecretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstPayload))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicatePayload))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectLoginWithInvalidCredentials() throws Exception {
        String registerPayload = """
                {
                    "email": "dmitry@delivx.io",
                    "password": "secretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        String wrongPasswordPayload = """
                {
                    "email": "dmitry@delivx.io",
                    "password": "wrongSecretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPasswordPayload))
                .andExpect(status().isUnauthorized());

        String unknownEmailPayload = """
                {
                    "email": "nobody@delivx.io",
                    "password": "secretPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownEmailPayload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedRequestToUsersMe() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequestWithMalformedBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer malformed.jwt.token"))
                .andExpect(status().isUnauthorized());
    }
}