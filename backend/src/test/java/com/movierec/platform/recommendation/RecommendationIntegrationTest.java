package com.movierec.platform.recommendation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Recommendation engine integration tests")
class RecommendationIntegrationTest extends AbstractPostgresIntegrationTest {

    private static final String RECOMMENDATIONS = "/api/v1/movies/recommendations";
    private static final String LISTS = "/api/v1/users/me/lists";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Recommendations require authentication")
    void recommendationsRequireAuthentication() throws Exception {
        mockMvc.perform(get(RECOMMENDATIONS)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("New users receive a cold-start mix")
    void newUserReceivesColdStartMix() throws Exception {
        AuthSession session = register("cold-start@example.com", "Новый");

        MvcResult result = mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coldStart").value(true))
                .andExpect(jsonPath("$.recommendations.length()").value(20))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode item : body.get("recommendations")) {
            assertThat(item.get("matchScore").asDouble()).isBetween(0.0, 1.0);
            assertThat(item.get("matchReason").asText()).isNotBlank();
        }
    }

    @Test
    @DisplayName("Cold-start mix respects the requested limit")
    void coldStartRespectsLimit() throws Exception {
        AuthSession session = register("cold-start-limit@example.com", "Новый");

        mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "5")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coldStart").value(true))
                .andExpect(jsonPath("$.recommendations.length()").value(5));
    }

    @Test
    @DisplayName("Recommendation limit is validated")
    void recommendationLimitIsValidated() throws Exception {
        AuthSession session = register("recommendation-limit@example.com", "Новый");

        mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "51")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Liking Nolan movies produces a personalized Nolan boost")
    void nolanBoostAfterPositiveInteractions() throws Exception {
        AuthSession session = register("nolan@example.com", "Кинолюб");
        upsert(session, 157336, "FAVORITE", 10, "Шедевр");
        upsert(session, 27205, "WATCHED", 10, null);

        MvcResult result = mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "10")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coldStart").value(false))
                .andReturn();

        JsonNode recommendations = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("recommendations");
        assertThat(recommendations.size()).isEqualTo(10);
        Set<Long> ids = new HashSet<>();
        boolean nolanReason = false;
        for (JsonNode item : recommendations) {
            ids.add(item.get("id").asLong());
            if (item.get("matchReason").asText().contains("Любимый режиссёр: Кристофер Нолан")) {
                nolanReason = true;
            }
        }
        assertThat(ids).doesNotContain(157336L, 27205L);
        assertThat(nolanReason).isTrue();
    }

    @Test
    @DisplayName("Already interacted statuses are excluded from recommendations")
    void allInteractedStatusesAreExcluded() throws Exception {
        AuthSession session = register("exclusion@example.com", "Кинолюб");
        upsert(session, 157336, "FAVORITE", 10, null);
        upsert(session, 155, "WATCHED", 9, null);
        upsert(session, 272, "WATCHING_LATER", null, null);

        String body = mockMvc.perform(get(RECOMMENDATIONS)
                        .param("limit", "50")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode recommendations = objectMapper.readTree(body).get("recommendations");

        Set<Long> ids = new HashSet<>();
        recommendations.forEach(item -> ids.add(item.get("id").asLong()));
        assertThat(ids).doesNotContain(157336L, 155L, 272L);
    }

    @Test
    @DisplayName("Onboarding genres bootstrap personalized recommendations")
    void onboardingGenresBootstrapPersonalization() throws Exception {
        AuthSession session = register("onboarding-recs@example.com", "Новый");
        mockMvc.perform(put("/api/v1/users/me/onboarding-genres")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferredGenres":["фантастика","драма"]}
                                """))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get(RECOMMENDATIONS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coldStart").value(false))
                .andReturn();

        JsonNode recommendations = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("recommendations");
        assertThat(recommendations.size()).isGreaterThan(0);
        boolean hasGenreReason = false;
        for (JsonNode item : recommendations) {
            if (item.get("matchReason").asText().contains("Совпадение по жанрам")) {
                hasGenreReason = true;
            }
        }
        assertThat(hasGenreReason).isTrue();
    }

    @Test
    @DisplayName("Recommendation output is deterministic")
    void recommendationsAreDeterministic() throws Exception {
        AuthSession session = register("deterministic@example.com", "Кинолюб");
        upsert(session, 157336, "FAVORITE", 10, null);

        String first = mockMvc.perform(get(RECOMMENDATIONS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(get(RECOMMENDATIONS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(first)).isEqualTo(objectMapper.readTree(second));
    }

    private void upsert(AuthSession session, long movieId, String status, Integer rating, String review)
            throws Exception {
        String body = """
                {"movieId":%d,"status":"%s"%s%s}
                """.formatted(
                movieId,
                status,
                rating == null ? "" : ",\"rating\":" + rating,
                review == null ? "" : ",\"review\":\"" + review + "\"");
        mockMvc.perform(post(LISTS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private AuthSession register(String email, String nickname) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"password123","nickname":"%s"}
                                """.formatted(email, nickname)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return new AuthSession(
                UUID.fromString(body.get("user").get("id").asText()),
                body.get("accessToken").asText());
    }

    private String bearer(AuthSession session) {
        return "Bearer " + session.accessToken();
    }

    private record AuthSession(UUID userId, String accessToken) {
    }
}
