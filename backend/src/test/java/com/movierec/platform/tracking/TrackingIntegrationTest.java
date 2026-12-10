package com.movierec.platform.tracking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Personal tracking, onboarding and review integration tests")
class TrackingIntegrationTest extends AbstractPostgresIntegrationTest {

    private static final String LISTS = "/api/v1/users/me/lists";
    private static final String ONBOARDING = "/api/v1/users/me/onboarding-genres";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserMovieInteractionRepository interactionRepository;

    @Autowired
    private MovieReviewRepository reviewRepository;

    @AfterEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /lists creates an interaction, Russian label and synchronized review")
    void createListEntrySyncsReview() throws Exception {
        AuthSession session = register("tracking-create@example.com", "Алиса");

        mockMvc.perform(post(LISTS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":157336,"status":"WATCHED","rating":10,
                                 "review":"Шедевр научной фантастики"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.interactionId").isNotEmpty())
                .andExpect(jsonPath("$.movieId").value(157336))
                .andExpect(jsonPath("$.title").value("Интерстеллар"))
                .andExpect(jsonPath("$.posterUrl").value(
                        "https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg"))
                .andExpect(jsonPath("$.status").value("WATCHED"))
                .andExpect(jsonPath("$.statusLabel").value("Просмотрено"))
                .andExpect(jsonPath("$.userRating").value(10))
                .andExpect(jsonPath("$.review").value("Шедевр научной фантастики"))
                .andExpect(jsonPath("$.movieRating").value(8.6))
                .andExpect(jsonPath("$.genres", hasItem("фантастика")));

        assertThat(interactionRepository.findByUserIdAndMovieId(session.userId(), 157336L)).isPresent();
        assertThat(reviewRepository.findByMovieIdOrderByCreatedAtDesc(157336L))
                .anyMatch(review -> review.getUserId().equals(session.userId())
                        && review.getContent().equals("Шедевр научной фантастики"));
    }

    @Test
    @DisplayName("Upserts update the same row without violating idx_user_movie_unique")
    void upsertUpdatesExistingInteraction() throws Exception {
        AuthSession session = register("tracking-update@example.com", "Борис");

        upsert(session, 157336, "WATCHING_LATER", 8, null)
                .andExpect(status().isCreated());
        upsert(session, 157336, "FAVORITE", 9, "Любимый фильм")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAVORITE"))
                .andExpect(jsonPath("$.statusLabel").value("Любимое"))
                .andExpect(jsonPath("$.userRating").value(9));

        upsert(session, 157336, "WATCHED", null, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusLabel").value("Просмотрено"))
                .andExpect(jsonPath("$.userRating").value(9))
                .andExpect(jsonPath("$.review").value("Любимый фильм"));

        assertThat(interactionRepository.findByUserIdOrderByUpdatedAtDesc(session.userId())).hasSize(1);
        assertThat(reviewRepository.findByMovieIdOrderByCreatedAtDesc(157336L))
                .filteredOn(review -> review.getUserId().equals(session.userId()))
                .hasSize(1);
    }

    @Test
    @DisplayName("GET /lists supports status filtering and updatedAt ordering")
    void listsAreFilteredByStatus() throws Exception {
        AuthSession session = register("tracking-filter@example.com", "Вера");
        upsert(session, 157336, "FAVORITE", 10, null);
        upsert(session, 27205, "WATCHING_LATER", null, null);
        upsert(session, 550, "WATCHED", 8, null);

        mockMvc.perform(get(LISTS).header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get(LISTS)
                        .param("status", "FAVORITE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].movieId").value(157336))
                .andExpect(jsonPath("$[0].status").value("FAVORITE"));

        mockMvc.perform(get(LISTS)
                        .param("status", "NOT_A_STATUS")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("DELETE removes an interaction and returns 404 on a repeated delete")
    void deleteRemovesInteraction() throws Exception {
        AuthSession session = register("tracking-delete@example.com", "Глеб");
        upsert(session, 157336, "WATCHED", 10, null);

        mockMvc.perform(delete(LISTS + "/157336")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isNoContent());

        assertThat(interactionRepository.findByUserIdAndMovieId(session.userId(), 157336L)).isEmpty();

        mockMvc.perform(delete(LISTS + "/157336")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MOVIE_NOT_IN_LIST"));
    }

    @Test
    @DisplayName("Invalid ratings, statuses and missing movie ids return 400")
    void invalidListPayloadsReturnBadRequest() throws Exception {
        AuthSession session = register("tracking-validation@example.com", "Дина");

        mockMvc.perform(post(LISTS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":157336,"status":"WATCHED","rating":11}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(LISTS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":157336,"status":"INVALID_STATUS"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(LISTS)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"WATCHED"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("Adding an unknown movie returns 404")
    void unknownMovieReturnsNotFound() throws Exception {
        AuthSession session = register("tracking-missing@example.com", "Егор");

        upsert(session, 999999, "WATCHED", 10, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MOVIE_NOT_FOUND"));
    }

    @Test
    @DisplayName("Onboarding genres are normalized, stored and returned with a Russian message")
    void onboardingGenresAreNormalizedAndStored() throws Exception {
        AuthSession session = register("onboarding@example.com", "Жанна");

        mockMvc.perform(put(ONBOARDING)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferredGenres":[" Фантастика ","ДРАМА","фантастика"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredGenres[0]").value("фантастика"))
                .andExpect(jsonPath("$.preferredGenres[1]").value("драма"))
                .andExpect(jsonPath("$.preferredGenres.length()").value(2))
                .andExpect(jsonPath("$.message").value("Любимые жанры успешно сохранены"));

        mockMvc.perform(get(ONBOARDING).header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredGenres[0]").value("фантастика"))
                .andExpect(jsonPath("$.preferredGenres[1]").value("драма"));

        User user = userRepository.findById(session.userId()).orElseThrow();
        assertThat(user.getPreferredGenres()).containsExactly("фантастика", "драма");
    }

    @Test
    @DisplayName("Onboarding rejects empty and blank genre lists")
    void onboardingRejectsEmptyGenres() throws Exception {
        AuthSession session = register("onboarding-invalid@example.com", "Зоя");

        mockMvc.perform(put(ONBOARDING)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferredGenres":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put(ONBOARDING)
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferredGenres":["   "]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Public reviews expose the author nickname and can be created by a user")
    void reviewsArePubliclyReadable() throws Exception {
        AuthSession session = register("reviews@example.com", "Игорь");

        mockMvc.perform(post("/api/v1/movies/157336/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Великолепная работа Нолана","rating":9}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movieId").value(157336))
                .andExpect(jsonPath("$.authorNickname").value("Игорь"))
                .andExpect(jsonPath("$.rating").value(9))
                .andExpect(jsonPath("$.content").value("Великолепная работа Нолана"));

        mockMvc.perform(get("/api/v1/movies/157336/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].authorNickname").value("Игорь"))
                .andExpect(jsonPath("$[0].userId").value(session.userId().toString()));
    }

    @Test
    @DisplayName("Creating a review synchronizes an existing interaction")
    void reviewSynchronizesExistingInteraction() throws Exception {
        AuthSession session = register("reviews-sync@example.com", "Кирилл");
        upsert(session, 157336, "WATCHED", 8, null);

        mockMvc.perform(post("/api/v1/movies/157336/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Пересмотрю ещё раз","rating":10}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get(LISTS).header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userRating").value(10))
                .andExpect(jsonPath("$[0].review").value("Пересмотрю ещё раз"));
    }

    @Test
    @DisplayName("Authenticated filmography includes userStatus and userRating")
    void personFilmographyIncludesUserState() throws Exception {
        AuthSession session = register("filmography@example.com", "Лев");
        upsert(session, 157336, "WATCHED", 9, null);

        MvcResult authenticated = mockMvc.perform(get("/api/v1/persons/525/movies")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode movie = findMovie(objectMapper.readTree(
                authenticated.getResponse().getContentAsString()), 157336L);
        assertThat(movie).isNotNull();
        assertThat(movie.get("userStatus").asText()).isEqualTo("WATCHED");
        assertThat(movie.get("userRating").asInt()).isEqualTo(9);

        MvcResult anonymous = mockMvc.perform(get("/api/v1/persons/525/movies"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode anonymousMovie = findMovie(objectMapper.readTree(
                anonymous.getResponse().getContentAsString()), 157336L);
        assertThat(anonymousMovie).isNotNull();
        assertThat(anonymousMovie.has("userStatus")).isFalse();
        assertThat(anonymousMovie.has("userRating")).isFalse();
    }

    @Test
    @DisplayName("All personal endpoints require authentication")
    void personalEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get(LISTS)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ONBOARDING)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(LISTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":157336,"status":"WATCHED"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/movies/157336/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Отзыв"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions upsert(
            AuthSession session, long movieId, String status, Integer rating, String review) throws Exception {
        String body = """
                {"movieId":%d,"status":"%s"%s%s}
                """.formatted(
                movieId,
                status,
                rating == null ? "" : ",\"rating\":" + rating,
                review == null ? "" : ",\"review\":\"" + review + "\"");
        return mockMvc.perform(post(LISTS)
                .header(HttpHeaders.AUTHORIZATION, bearer(session))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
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

    private JsonNode findMovie(JsonNode array, long id) {
        for (JsonNode node : array) {
            if (node.get("id").asLong() == id) {
                return node;
            }
        }
        return null;
    }

    private record AuthSession(UUID userId, String accessToken) {
    }
}
