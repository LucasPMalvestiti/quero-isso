package com.lucaspmalvestiti.queroisso.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

@SpringBootTest
@AutoConfigureMockMvc
public class ConsumerAccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConsumerAccountService consumerAccountService;

    @Test
    void shouldCreateConsumerAccountWithValidRequest(
            @Autowired JdbcTemplate jdbcTemplate,
            @Autowired PasswordEncoder passwordEncoder) throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/consumers")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "%s",
                                            "password": "password123"
                                         }
                                         """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String storedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM consumer_accounts WHERE email = ?",
                String.class,
                email
        );

        assertNotEquals("password123", storedHash);
        assertTrue(passwordEncoder.matches("password123", storedHash));
    }

    @Test
    void shouldNotCreateConsumerAccountWithInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/consumers")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "invalid",
                                            "password": "short"
                                         }
                                         """))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @MethodSource("passwordBoundaryCases")
    void shouldValidatePasswordUtf8ByteLimit(String password, int expectedStatus) throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/api/consumers")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "%s",
                                            "password": "%s"
                                         }
                                         """.formatted(email, password)))
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> passwordBoundaryCases() {
        return Stream.of(
                Arguments.of("a".repeat(72), 201),
                Arguments.of("a".repeat(73), 400),
                Arguments.of("é".repeat(36), 201),
                Arguments.of("é".repeat(37), 400)
        );
    }

    @Test
    void shouldNotCreateConsumerAccountWithExistentEmail() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/consumers")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "%s",
                                            "password": "password123"
                                         }
                                         """.formatted(email)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/consumers")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "%s",
                                            "password": "password123"
                                         }
                                         """.formatted(email.toUpperCase(Locale.ROOT))))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectRegistrationWithoutCsrfToken() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/consumers")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {
                                            "email": "%s",
                                            "password": "password123"
                                         }
                                         """.formatted(email)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnAuthenticatedConsumerProfile() throws Exception {
        LoginResult loginResult = createAuthenticatedConsumer();

        mockMvc.perform(get("/api/consumers/me").session(loginResult.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                                   .value(loginResult.account().getId().toString()))
                .andExpect(jsonPath("$.email")
                                   .value(loginResult.account().getEmail()));
    }

    @Test
    void shouldRejectUnauthenticatedProfileRequest() throws Exception {
        mockMvc.perform(get("/api/consumers/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectProfileRequestWithAnonymousSession() throws Exception {
        MvcResult csrfResult = mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);

        assertNotNull(session);

        mockMvc.perform(get("/api/consumers/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnOnlyAuthenticatedConsumerInformation() throws Exception {
        LoginResult firstConsumer = createAuthenticatedConsumer();
        LoginResult secondConsumer = createAuthenticatedConsumer();

        mockMvc.perform(get("/api/consumers/me").session(firstConsumer.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                                   .value(firstConsumer.account().getId().toString()))
                .andExpect(jsonPath("$.email")
                                   .value(firstConsumer.account().getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get("/api/consumers/me").session(secondConsumer.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                                   .value(secondConsumer.account().getId().toString()))
                .andExpect(jsonPath("$.email")
                                   .value(secondConsumer.account().getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "MERCHANT")
    void shouldRejectProfileRequestWithoutConsumerRole() throws Exception {
        mockMvc.perform(get("/api/consumers/me"))
                .andExpect(status().isForbidden());
    }

    private record LoginResult(
            ConsumerAccount account,
            MockHttpSession session
    ) {}

    private LoginResult createAuthenticatedConsumer() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";
        String password = "password123";
        ConsumerAccount account = consumerAccountService.createAccount(email, password);

        MvcResult loginResult = mockMvc
                .perform(post("/api/consumers/login")
                                 .with(csrf().asHeader())
                                 .contentType(MediaType.APPLICATION_JSON)
                                 .content("""
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)))
                .andExpect(status().isNoContent())
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        return new LoginResult(account, session);
    }

}
