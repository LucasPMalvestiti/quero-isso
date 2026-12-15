package com.lucaspmalvestiti.queroisso.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.lucaspmalvestiti.queroisso.account.authentication.ConsumerPrincipal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

@SpringBootTest
@AutoConfigureMockMvc
public class ConsumerAuthenticationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConsumerAccountService consumerAccountService;
    private static final String DEFAULT_PASSWORD = "password123";

    @Test
    void shouldLoginWithValidCredentials() throws Exception {
        ConsumerAccount account = createConsumer();

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail(), DEFAULT_PASSWORD)))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldLoginWithCaseInsensitiveEmail() throws Exception {
        ConsumerAccount account = createConsumer();

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail().toUpperCase(Locale.ROOT),
                                                   DEFAULT_PASSWORD)))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldRejectInvalidPassword() throws Exception {
        ConsumerAccount account = createConsumer();

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail(), "pass")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnknownEmail() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(email, DEFAULT_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken() throws Exception {
        ConsumerAccount account = createConsumer();

        mockMvc.perform(post("/api/consumers/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail(), DEFAULT_PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectLoginWithInvalidCsrfToken() throws Exception {
        ConsumerAccount account = createConsumer();

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().useInvalidToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail(), DEFAULT_PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource("passwordBoundaryCases")
    void shouldValidatePasswordUtf8ByteLimit(
            String registeredPassword,
            String loginPassword,
            int expectedStatus) throws Exception {

        ConsumerAccount account = createConsumer(registeredPassword);

        mockMvc.perform(post("/api/consumers/login")
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(account.getEmail(), loginPassword)))
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> passwordBoundaryCases() {
        return Stream.of(
                Arguments.of("a".repeat(72), "a".repeat(72), 204),
                Arguments.of("a".repeat(72), "a".repeat(73), 400),
                Arguments.of("é".repeat(36), "é".repeat(36), 204),
                Arguments.of("é".repeat(36), "é".repeat(37), 400)
        );
    }


    @Test
    void shouldPersistAuthenticationInSession() throws Exception {
        LoginResult result = loginWithRealCsrf();

        SecurityContext context = (SecurityContext) result.session()
                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

        assertNotNull(context);
        assertNotNull(context.getAuthentication());
        assertTrue(context.getAuthentication().isAuthenticated());

        ConsumerPrincipal principal = assertInstanceOf(
                ConsumerPrincipal.class,
                context.getAuthentication().getPrincipal()
        );

        assertEquals(result.account().getId(), principal.getUuid());
        assertEquals(result.account().getEmail(), principal.getUsername());

        mockMvc.perform(get("/api/csrf").session(result.session()))
                .andExpect(status().isOk())
                .andExpect(authenticated()
                                   .withUsername(result.account().getEmail()));
    }

    @Test
    void shouldRotateSessionIdAfterLogin() throws Exception {
        LoginResult result = loginWithRealCsrf();
        assertNotEquals(result.previousSessionId(), result.session().getId());
    }

    @Test
    void shouldRejectPreviousCsrfTokenAfterLogin() throws Exception {
        LoginResult result = loginWithRealCsrf();

        mockMvc.perform(post("/api/consumers/login").session(result.session())
                                .header(result.csrfHeader(), result.previousCsrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(result.account().getEmail(), DEFAULT_PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLogoutAuthenticatedConsumer() throws Exception {
        LoginResult result = loginWithRealCsrf();

        logoutWithRealCsrf(result.session()).andExpect(status().isNoContent());
    }

    @Test
    void shouldInvalidateSessionAfterLogout() throws Exception {
        LoginResult result = loginWithRealCsrf();

        logoutWithRealCsrf(result.session()).andExpect(status().isNoContent());
        assertTrue(result.session().isInvalid());
    }

    @Test
    void shouldExpireSessionCookieAfterLogout() throws Exception {
        LoginResult result = loginWithRealCsrf();

        logoutWithRealCsrf(result.session())
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("JSESSIONID", 0));
    }

    @Test
    void shouldRejectProfileRequestAfterLogout() throws Exception {
        LoginResult result = loginWithRealCsrf();

        mockMvc.perform(get("/api/consumers/me").session(result.session()))
                .andExpect(status().isOk());

        logoutWithRealCsrf(result.session()).andExpect(status().isNoContent());
        assertTrue(result.session().isInvalid());

        mockMvc.perform(get("/api/consumers/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken() throws Exception {
        LoginResult result = loginWithRealCsrf();

        mockMvc.perform(post("/api/consumers/logout").session(result.session()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/consumers/me").session(result.session()))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectLogoutWithInvalidCsrfToken() throws Exception {
        LoginResult result = loginWithRealCsrf();

        mockMvc.perform(post("/api/consumers/logout").session(result.session())
                                .header("X-CSRF-TOKEN", "invalid-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/consumers/me").session(result.session()))
                .andExpect(status().isOk());
    }


    private ConsumerAccount createConsumer() {
        return createConsumer(DEFAULT_PASSWORD);
    }

    private ConsumerAccount createConsumer(String password) {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";

        return consumerAccountService.createAccount(email, password);
    }

    private String loginBody(String email, String password) {
        return """
               {
                   "email": "%s",
                   "password": "%s"
               }
               """.formatted(email, password);
    }

    private record LoginResult(
            ConsumerAccount account,
            MockHttpSession session,
            String previousSessionId,
            String csrfHeader,
            String previousCsrfToken
    ) {
    }

    private LoginResult loginWithRealCsrf() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@example.com";

        ConsumerAccount account = consumerAccountService.createAccount(email, "password123");

        MvcResult csrfResult = mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);

        assertNotNull(session);

        String previousSessionId = session.getId();
        String response = csrfResult.getResponse().getContentAsString();
        String csrfHeader = JsonPath.read(response, "$.headerName");
        String csrfToken = JsonPath.read(response, "$.token");

        MvcResult loginResult = mockMvc.perform(post("/api/consumers/login")
                                                        .session(session)
                                                        .with(request -> {
                                                            request.setRequestedSessionId(
                                                                    previousSessionId);
                                                            request.setRequestedSessionIdFromCookie(
                                                                    true);
                                                            return request;
                                                        })
                                                        .header(csrfHeader, csrfToken)
                                                        .contentType(MediaType.APPLICATION_JSON)
                                                        .content("""
                                                                 {
                                                                     "email": "%s",
                                                                     "password": "password123"
                                                                 }
                                                                 """.formatted(email)))
                .andExpect(status().isNoContent())
                .andReturn();

        MockHttpSession authenticatedSession = (MockHttpSession) loginResult.getRequest()
                .getSession(false);

        assertNotNull(authenticatedSession);

        return new LoginResult(
                account,
                authenticatedSession,
                previousSessionId,
                csrfHeader,
                csrfToken
        );
    }

    private ResultActions logoutWithRealCsrf(
            MockHttpSession session) throws Exception {

        MvcResult csrfResult = mockMvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();

        String response = csrfResult.getResponse().getContentAsString();

        String csrfHeader = JsonPath.read(response, "$.headerName");
        String csrfToken = JsonPath.read(response, "$.token");

        return mockMvc.perform(post("/api/consumers/logout")
                                       .session(session)
                                       .header(csrfHeader, csrfToken));
    }

}
