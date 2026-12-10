package com.movierec.platform.rooms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movierec.platform.rooms.entity.RoomSession;
import com.movierec.platform.rooms.repository.RoomSessionRepository;
import com.movierec.platform.rooms.repository.SessionMovieDeckRepository;
import com.movierec.platform.rooms.repository.SessionParticipantRepository;
import com.movierec.platform.rooms.repository.SessionVoteRepository;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Collaborative room integration tests")
class RoomIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomSessionRepository roomRepository;

    @Autowired
    private SessionParticipantRepository participantRepository;

    @Autowired
    private SessionMovieDeckRepository deckRepository;

    @Autowired
    private SessionVoteRepository voteRepository;

    @AfterEach
    void cleanUsers() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Host creates an active room with PIN, normalized filters and a deck")
    void hostCreatesRoomWithDeck() throws Exception {
        AuthSession host = register("room-host@example.com", "Хозяин");

        JsonNode room = createRoom(host, """
                {"deckSource":"ALGORITHMIC","genreFilters":[" Фантастика ","ДРАМА"]}
                """, 201);

        assertThat(room.get("sessionId").asText()).isNotBlank();
        assertThat(room.get("pinCode").asText()).matches("[A-Z2-9]{4}");
        assertThat(room.get("hostUserId").asText()).isEqualTo(host.userId().toString());
        assertThat(room.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(room.get("genreFilters").get(0).asText()).isEqualTo("фантастика");
        assertThat(room.get("genreFilters").get(1).asText()).isEqualTo("драма");
        assertThat(room.get("participants").size()).isEqualTo(1);
        assertThat(room.get("participants").get(0).get("nickname").asText()).isEqualTo("Хозяин");
        assertThat(room.get("deckSize").asLong()).isGreaterThan(0);

        UUID sessionId = UUID.fromString(room.get("sessionId").asText());
        assertThat(participantRepository.countBySessionId(sessionId)).isEqualTo(1);
        assertThat(deckRepository.countBySessionId(sessionId)).isGreaterThan(0);
    }

    @Test
    @DisplayName("Joining is case-insensitive, idempotent and regenerates the deck before votes")
    void joinRoomIsIdempotentAndRegeneratesDeck() throws Exception {
        AuthSession host = register("room-host2@example.com", "Хозяин");
        AuthSession friend = register("room-friend@example.com", "Друг");
        JsonNode room = createRoom(host, """
                {"deckSource":"ALGORITHMIC"}
                """, 201);
        String pin = room.get("pinCode").asText();

        watch(friend, 157336L);

        mockMvc.perform(post("/api/v1/rooms/" + pin.toLowerCase() + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participants.length()").value(2));

        mockMvc.perform(post("/api/v1/rooms/" + pin + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participants.length()").value(2));

        JsonNode deck = getDeck(host, pin);
        boolean containsWatched = false;
        for (JsonNode card : deck.get("cards")) {
            if (card.get("movieId").asLong() == 157336L) {
                containsWatched = true;
            }
        }
        assertThat(containsWatched).isFalse();
        assertThat(deck.get("cards").size()).isGreaterThan(0);

        UUID sessionId = UUID.fromString(room.get("sessionId").asText());
        assertThat(participantRepository.countBySessionId(sessionId)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deck access is forbidden to non-participants")
    void deckRequiresParticipant() throws Exception {
        AuthSession host = register("room-host3@example.com", "Хозяин");
        AuthSession stranger = register("room-stranger@example.com", "Чужой");
        String pin = createRoom(host, """
                {"deckSource":"TOP_RATED"}
                """, 201).get("pinCode").asText();

        mockMvc.perform(get("/api/v1/rooms/" + pin + "/deck")
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("Доступ к колоде разрешён только участникам комнаты"));

        mockMvc.perform(post("/api/v1/rooms/" + pin + "/vote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(stranger))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"deckMovieId":"00000000-0000-0000-0000-000000000000","vote":"LIKE"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("All participants liking the same card creates a consensus match")
    void swipeVotingCreatesConsensusMatch() throws Exception {
        AuthSession host = register("room-host4@example.com", "Хозяин");
        AuthSession friend = register("room-friend2@example.com", "Друг");
        String pin = createRoom(host, """
                {"deckSource":"ALGORITHMIC"}
                """, 201).get("pinCode").asText();
        join(friend, pin);

        JsonNode deck = getDeck(host, pin);
        JsonNode card = deck.get("cards").get(0);
        UUID deckMovieId = UUID.fromString(card.get("deckMovieId").asText());
        long movieId = card.get("movieId").asLong();

        mockMvc.perform(get("/api/v1/rooms/" + pin + "/result")
                        .header(HttpHeaders.AUTHORIZATION, bearer(host)))
                .andExpect(status().isNoContent());

        vote(host, pin, deckMovieId, "LIKE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteRecorded").value(true))
                .andExpect(jsonPath("$.matchAchieved").value(false))
                .andExpect(jsonPath("$.matchedMovie").value(org.hamcrest.Matchers.nullValue()));

        vote(host, pin, deckMovieId, "LIKE")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_VOTE"));

        vote(friend, pin, deckMovieId, "LIKE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteRecorded").value(true))
                .andExpect(jsonPath("$.matchAchieved").value(true))
                .andExpect(jsonPath("$.matchedMovie.id").value(movieId));

        mockMvc.perform(get("/api/v1/rooms/" + pin + "/result")
                        .header(HttpHeaders.AUTHORIZATION, bearer(host)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.matchedMovie.id").value(movieId));

        mockMvc.perform(get("/api/v1/rooms/" + pin)
                        .header(HttpHeaders.AUTHORIZATION, bearer(host)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.matchAchieved").value(true))
                .andExpect(jsonPath("$.matchedMovie.id").value(movieId));

        AuthSession late = register("room-late@example.com", "Опоздавший");
        mockMvc.perform(post("/api/v1/rooms/" + pin + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(late)))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("ROOM_CLOSED"));
    }

    @Test
    @DisplayName("Room state polling exposes deck size and match state")
    void roomStatePolling() throws Exception {
        AuthSession host = register("room-host5@example.com", "Хозяин");
        JsonNode room = createRoom(host, """
                {"deckSource":"TOP_RATED"}
                """, 201);
        String pin = room.get("pinCode").asText();

        mockMvc.perform(get("/api/v1/rooms/" + pin)
                        .header(HttpHeaders.AUTHORIZATION, bearer(host)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(room.get("sessionId").asText()))
                .andExpect(jsonPath("$.pinCode").value(pin))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalDeckSize").value(room.get("deckSize").asInt()))
                .andExpect(jsonPath("$.matchAchieved").value(false))
                .andExpect(jsonPath("$.matchedMovie").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.participants.length()").value(1));
    }

    @Test
    @DisplayName("Collection presets validate collectionId and expose the franchise deck")
    void collectionPresetAndValidation() throws Exception {
        AuthSession host = register("room-host6@example.com", "Хозяин");

        JsonNode room = createRoom(host, """
                {"deckSource":"COLLECTION","collectionId":119}
                """, 201);
        assertThat(room.get("deckSize").asLong()).isEqualTo(3);
        JsonNode deck = getDeck(host, room.get("pinCode").asText());
        assertThat(deck.get("cards").size()).isEqualTo(3);
        assertThat(deck.get("cards").get(0).get("title").asText()).contains("Братство Кольца");

        createRoom(host, """
                {"deckSource":"COLLECTION"}
                """, 400);
        createRoom(host, """
                {"deckSource":"COLLECTION","collectionId":999999}
                """, 404);
    }

    @Test
    @DisplayName("A room cannot exceed six participants")
    void roomCannotExceedSixParticipants() throws Exception {
        AuthSession host = register("room-host7@example.com", "Хозяин");
        String pin = createRoom(host, """
                {"deckSource":"TOP_RATED"}
                """, 201).get("pinCode").asText();

        List<AuthSession> friends = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            AuthSession friend = register("room-limit" + i + "@example.com", "Друг " + i);
            friends.add(friend);
            join(friend, pin);
        }
        assertThat(participantRepository.countBySessionId(
                roomRepository.findByPinCodeIgnoreCase(pin).orElseThrow().getId())).isEqualTo(6);

        AuthSession seventh = register("room-seventh@example.com", "Седьмой");
        mockMvc.perform(post("/api/v1/rooms/" + pin + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(seventh)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_FULL"))
                .andExpect(jsonPath("$.message").value("В комнате достигнут максимум участников (6 человек)"));
    }

    @Test
    @DisplayName("Expired rooms reject joins with 410 Gone")
    void expiredRoomRejectsJoin() throws Exception {
        AuthSession host = register("room-host8@example.com", "Хозяин");
        AuthSession friend = register("room-friend8@example.com", "Друг");
        String pin = createRoom(host, """
                {"deckSource":"TOP_RATED"}
                """, 201).get("pinCode").asText();

        RoomSession room = roomRepository.findByPinCodeIgnoreCase(pin).orElseThrow();
        // Keep the DB check (expires_at > created_at) valid while making the room expired.
        room.setCreatedAt(Instant.now().minusSeconds(3 * 3600));
        room.setExpiresAt(Instant.now().minusSeconds(3600));
        roomRepository.saveAndFlush(room);

        mockMvc.perform(post("/api/v1/rooms/" + pin + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("ROOM_CLOSED"));

        assertThat(roomRepository.findByPinCodeIgnoreCase(pin).orElseThrow().getStatus())
                .isEqualTo(RoomSessionStatus.EXPIRED);
    }

    @Test
    @DisplayName("Voting rejects a card from another room or a missing room")
    void voteValidation() throws Exception {
        AuthSession host = register("room-host9@example.com", "Хозяин");
        String pin = createRoom(host, """
                {"deckSource":"TOP_RATED"}
                """, 201).get("pinCode").asText();

        vote(host, pin, UUID.randomUUID(), "LIKE")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DECK_MOVIE_MISMATCH"));

        mockMvc.perform(post("/api/v1/rooms/ZZZZ/vote")
                        .header(HttpHeaders.AUTHORIZATION, bearer(host))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"deckMovieId":"00000000-0000-0000-0000-000000000000","vote":"LIKE"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROOM_NOT_FOUND"));
    }

    private JsonNode createRoom(AuthSession host, String body, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/rooms")
                        .header(HttpHeaders.AUTHORIZATION, bearer(host))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getDeck(AuthSession session, String pin) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/rooms/" + pin + "/deck")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void join(AuthSession session, String pin) throws Exception {
        mockMvc.perform(post("/api/v1/rooms/" + pin + "/join")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session)))
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions vote(
            AuthSession session, String pin, UUID deckMovieId, String vote) throws Exception {
        return mockMvc.perform(post("/api/v1/rooms/" + pin + "/vote")
                .header(HttpHeaders.AUTHORIZATION, bearer(session))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"deckMovieId":"%s","vote":"%s"}
                        """.formatted(deckMovieId, vote)));
    }

    private void watch(AuthSession session, long movieId) throws Exception {
        mockMvc.perform(post("/api/v1/users/me/lists")
                        .header(HttpHeaders.AUTHORIZATION, bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":%d,"status":"WATCHED","rating":10}
                                """.formatted(movieId)))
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
