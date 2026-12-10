package com.movierec.platform.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Authentication API integration tests")
class AuthIntegrationTest extends AbstractPostgresIntegrationTest {

    private static final String REGISTER_BODY = """
            {
              "email": "%s",
              "password": "%s",
              "nickname": "%s"
            }
            """;

    private static final String LOGIN_BODY = """
            {
              "email": "%s",
              "password": "%s"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /register returns 201, JWT pair and a persisted BCrypt hash")
    void registerReturnsCreatedWithTokens() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY.formatted("User@Example.COM", "password123", "  Alice  ")))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.id").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("user@example.com"))
                .andExpect(jsonPath("$.user.nickname").value("Alice"))
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"))
                .andReturn();

        Optional<User> saved = userRepository.findByEmail("user@example.com");
        assertThat(saved).isPresent();
        assertThat(saved.get().getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.get().getPasswordHash())).isTrue();
        assertThat(saved.get().getPreferredGenres()).isEmpty();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("accessToken").asText()).isNotBlank();
        assertThat(body.get("refreshToken").asText()).isNotBlank();
    }

    @Test
    @DisplayName("POST /register returns 400 with field errors for invalid input")
    void registerReturnsBadRequestForInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY.formatted("not-an-email", "short", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Ошибка валидации"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.nickname").exists());

        assertThat(userRepository.count()).isZero();
    }

    @Test
    @DisplayName("POST /register returns 409 for an already registered email")
    void registerReturnsConflictForDuplicateEmail() throws Exception {
        register("duplicate@example.com", "password123", "First");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY.formatted("DUPLICATE@example.com", "password456", "Second")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.status").value(409));

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("POST /login returns 200 with JWT pair for valid credentials")
    void loginReturnsOkWithTokens() throws Exception {
        register("login@example.com", "password123", "Login User");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY.formatted("LOGIN@example.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("login@example.com"))
                .andExpect(jsonPath("$.user.nickname").value("Login User"));
    }

    @Test
    @DisplayName("POST /login returns 401 for a wrong password")
    void loginReturnsUnauthorizedForWrongPassword() throws Exception {
        register("wrong@example.com", "password123", "Wrong Password");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY.formatted("wrong@example.com", "not-the-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("POST /login returns 401 for an unknown email")
    void loginReturnsUnauthorizedForUnknownEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY.formatted("missing@example.com", "password123")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("Secured endpoints reject requests without a bearer token")
    void securedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, org.hamcrest.Matchers.containsString("application/json")))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/users/me"));
    }

    @Test
    @DisplayName("A valid access token authenticates the request through the JWT filter")
    void accessTokenAuthenticatesRequest() throws Exception {
        JsonNode tokens = register("token@example.com", "password123", "Token User");

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("accessToken").asText()))
                // No user profile controller exists yet, so authentication is proven by
                // passing security and reaching the dispatcher (404 instead of 401).
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Refresh tokens cannot access secured endpoints")
    void refreshTokenIsRejectedByAccessFilter() throws Exception {
        JsonNode tokens = register("refresh@example.com", "password123", "Refresh User");

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("refreshToken").asText()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("Malformed or tampered tokens are rejected")
    void malformedTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        JsonNode tokens = register("tampered@example.com", "password123", "Tampered");
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("accessToken").asText() + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Public catalog reads and health checks do not require authentication")
    void publicEndpointsRemainAccessible() throws Exception {
        mockMvc.perform(get("/api/v1/movies/550"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Бойцовский клуб"));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("The personalized recommendations endpoint requires authentication")
    void recommendationsEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/movies/recommendations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        JsonNode tokens = register("recommendations@example.com", "password123", "Recs");
        mockMvc.perform(get("/api/v1/movies/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coldStart").value(true))
                .andExpect(jsonPath("$.recommendations").isArray());
    }

    @Test
    @DisplayName("CORS preflight requests are answered for configured origins")
    void corsPreflightIsAllowed() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .options("/api/v1/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(header().exists(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS));
    }

    private JsonNode register(String email, String password, String nickname) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_BODY.formatted(email, password, nickname)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
