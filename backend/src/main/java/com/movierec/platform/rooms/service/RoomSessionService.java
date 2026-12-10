package com.movierec.platform.rooms.service;

import com.movierec.platform.catalog.dto.MovieDetailsDto;
import com.movierec.platform.catalog.entity.CachedMovie;
import com.movierec.platform.catalog.exception.CollectionNotFoundException;
import com.movierec.platform.catalog.exception.MovieNotFoundException;
import com.movierec.platform.catalog.mapper.CatalogMapper;
import com.movierec.platform.catalog.repository.CachedMovieRepository;
import com.movierec.platform.rooms.DeckSource;
import com.movierec.platform.rooms.RoomSessionStatus;
import com.movierec.platform.rooms.VoteType;
import com.movierec.platform.rooms.dto.CreateRoomRequest;
import com.movierec.platform.rooms.dto.DeckCardDto;
import com.movierec.platform.rooms.dto.RoomDeckResponse;
import com.movierec.platform.rooms.dto.RoomParticipantDto;
import com.movierec.platform.rooms.dto.RoomResponse;
import com.movierec.platform.rooms.dto.RoomResultResponse;
import com.movierec.platform.rooms.dto.RoomStateResponse;
import com.movierec.platform.rooms.dto.VoteRequest;
import com.movierec.platform.rooms.dto.VoteResponse;
import com.movierec.platform.rooms.entity.RoomSession;
import com.movierec.platform.rooms.entity.SessionMatch;
import com.movierec.platform.rooms.entity.SessionMovieDeck;
import com.movierec.platform.rooms.entity.SessionParticipant;
import com.movierec.platform.rooms.entity.SessionVote;
import com.movierec.platform.rooms.exception.DeckMovieMismatchException;
import com.movierec.platform.rooms.exception.DuplicateVoteException;
import com.movierec.platform.rooms.exception.InvalidRoomRequestException;
import com.movierec.platform.rooms.exception.RoomAccessDeniedException;
import com.movierec.platform.rooms.exception.RoomClosedException;
import com.movierec.platform.rooms.exception.RoomFullException;
import com.movierec.platform.rooms.exception.RoomNotFoundException;
import com.movierec.platform.rooms.repository.RoomSessionRepository;
import com.movierec.platform.rooms.repository.SessionMatchRepository;
import com.movierec.platform.rooms.repository.SessionMovieDeckRepository;
import com.movierec.platform.rooms.repository.SessionParticipantRepository;
import com.movierec.platform.rooms.repository.SessionVoteRepository;
import com.movierec.platform.user.User;
import com.movierec.platform.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoomSessionService {

    private static final int MAX_PARTICIPANTS = 6;
    private static final int PIN_GENERATION_ATTEMPTS = 30;
    private static final Duration ROOM_TTL = Duration.ofHours(2);

    private final RoomSessionRepository roomRepository;
    private final SessionParticipantRepository participantRepository;
    private final SessionMovieDeckRepository deckRepository;
    private final SessionVoteRepository voteRepository;
    private final SessionMatchRepository matchRepository;
    private final CachedMovieRepository movieRepository;
    private final UserRepository userRepository;
    private final MovieDeckService deckService;
    private final RoomPinGenerator pinGenerator;
    private final CatalogMapper catalogMapper;

    @Transactional
    public RoomResponse createRoom(UUID hostUserId, CreateRoomRequest request) {
        validateCreateRequest(request);
        Instant now = Instant.now();
        RoomSession room = RoomSession.builder()
                .pinCode(generateUniquePin())
                .hostUserId(hostUserId)
                .deckSource(request.deckSource())
                .collectionId(request.collectionId())
                .genreFilters(normalizeGenres(request.genreFilters()))
                .status(RoomSessionStatus.ACTIVE)
                .createdAt(now)
                .expiresAt(now.plus(ROOM_TTL))
                .build();
        room = roomRepository.saveAndFlush(room);

        participantRepository.saveAndFlush(SessionParticipant.builder()
                .sessionId(room.getId())
                .userId(hostUserId)
                .joinedAt(now)
                .build());

        deckService.generateDeck(room);
        return toRoomResponse(room);
    }

    @Transactional(noRollbackFor = RoomClosedException.class)
    public RoomResponse joinRoom(UUID userId, String code) {
        RoomSession room = findRoom(code);
        refreshExpiration(room);
        if (room.getStatus() != RoomSessionStatus.ACTIVE) {
            throw new RoomClosedException();
        }

        if (participantRepository.existsBySessionIdAndUserId(room.getId(), userId)) {
            return toRoomResponse(room);
        }
        if (participantRepository.countBySessionId(room.getId()) >= MAX_PARTICIPANTS) {
            throw new RoomFullException();
        }

        participantRepository.saveAndFlush(SessionParticipant.builder()
                .sessionId(room.getId())
                .userId(userId)
                .joinedAt(Instant.now())
                .build());

        if (voteRepository.countBySessionId(room.getId()) == 0) {
            deckService.generateDeck(room);
        }
        return toRoomResponse(room);
    }

    @Transactional
    public RoomStateResponse getRoomState(String code) {
        RoomSession room = findRoom(code);
        refreshExpiration(room);
        Optional<SessionMatch> match = matchRepository.findBySessionId(room.getId());
        return new RoomStateResponse(
                room.getId(),
                room.getPinCode(),
                room.getHostUserId(),
                room.getStatus(),
                room.getDeckSource(),
                room.getCollectionId(),
                room.getGenreFilters(),
                room.getExpiresAt(),
                participantDtos(room.getId()),
                deckRepository.countBySessionId(room.getId()),
                match.isPresent(),
                match.map(value -> movieDetails(value.getMatchedMovieId())).orElse(null));
    }

    @Transactional
    public RoomDeckResponse getDeck(UUID userId, String code) {
        RoomSession room = findRoom(code);
        refreshExpiration(room);
        SessionParticipant participant = participantRepository
                .findBySessionIdAndUserId(room.getId(), userId)
                .orElseThrow(RoomAccessDeniedException::new);

        List<SessionParticipant> participants = participantRepository
                .findBySessionIdOrderByJoinedAtAsc(room.getId());
        Map<UUID, VoteType> votes = voteRepository.findByParticipantId(participant.getId()).stream()
                .collect(Collectors.toMap(SessionVote::getDeckMovieId, SessionVote::getVote, (first, ignored) -> first));

        List<SessionMovieDeck> deck = deckRepository.findBySessionIdOrderBySequenceOrderAsc(room.getId());
        Map<Long, CachedMovie> movies = movieRepository.findAllById(
                        deck.stream().map(SessionMovieDeck::getMovieId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(CachedMovie::getId, Function.identity()));

        List<DeckCardDto> cards = new ArrayList<>();
        for (SessionMovieDeck card : deck) {
            CachedMovie movie = movies.get(card.getMovieId());
            if (movie == null) {
                continue;
            }
            cards.add(new DeckCardDto(
                    card.getId(),
                    card.getSequenceOrder(),
                    movie.getId(),
                    movie.getTitle(),
                    movie.getOriginalTitle(),
                    movie.getReleaseYear(),
                    movie.getRating(),
                    mediaUrl(movie),
                    movie.getTrailerYoutubeId(),
                    movie.getDirector(),
                    movie.getGenres(),
                    movie.getOverview(),
                    movie.getTopCast(),
                    votes.get(card.getId())));
        }

        return new RoomDeckResponse(
                room.getId(),
                room.getPinCode(),
                room.getStatus(),
                room.getDeckSource(),
                room.getCollectionId(),
                room.getGenreFilters(),
                participants.size(),
                participantDtos(participants),
                cards);
    }

    @Transactional(noRollbackFor = RoomClosedException.class)
    public VoteResponse vote(UUID userId, String code, VoteRequest request) {
        RoomSession room = findRoom(code);
        refreshExpiration(room);
        if (room.getStatus() != RoomSessionStatus.ACTIVE) {
            throw new RoomClosedException();
        }

        SessionParticipant participant = participantRepository
                .findBySessionIdAndUserId(room.getId(), userId)
                .orElseThrow(RoomAccessDeniedException::new);
        SessionMovieDeck card = deckRepository
                .findByIdAndSessionId(request.deckMovieId(), room.getId())
                .orElseThrow(DeckMovieMismatchException::new);

        if (voteRepository.existsByParticipantIdAndDeckMovieId(participant.getId(), card.getId())) {
            throw new DuplicateVoteException();
        }

        Instant now = Instant.now();
        SessionVote vote = SessionVote.builder()
                .id(UUID.randomUUID())
                .createdAt(now)
                .participantId(participant.getId())
                .deckMovieId(card.getId())
                .vote(request.vote())
                .build();
        voteRepository.saveAndFlush(vote);

        if (request.vote() == VoteType.LIKE) {
            long totalParticipants = participantRepository.countBySessionId(room.getId());
            long likeCount = voteRepository.countByDeckMovieIdAndVote(card.getId(), VoteType.LIKE);
            if (totalParticipants >= 2 && likeCount == totalParticipants) {
                SessionMatch match = matchRepository.findBySessionId(room.getId())
                        .orElseGet(() -> matchRepository.saveAndFlush(SessionMatch.builder()
                                .sessionId(room.getId())
                                .matchedMovieId(card.getMovieId())
                                .matchedAt(Instant.now())
                                .build()));
                room.setStatus(RoomSessionStatus.FINISHED);
                roomRepository.save(room);
                return new VoteResponse(true, true, movieDetails(match.getMatchedMovieId()));
            }
        }

        return new VoteResponse(true, false, null);
    }

    @Transactional
    public Optional<RoomResultResponse> getResult(String code) {
        RoomSession room = findRoom(code);
        refreshExpiration(room);
        return matchRepository.findBySessionId(room.getId())
                .map(match -> new RoomResultResponse(
                        room.getId(),
                        room.getPinCode(),
                        room.getStatus(),
                        match.getMatchedAt(),
                        movieDetails(match.getMatchedMovieId())));
    }

    private void validateCreateRequest(CreateRoomRequest request) {
        if (request.deckSource() == DeckSource.COLLECTION) {
            if (request.collectionId() == null) {
                throw new InvalidRoomRequestException(
                        "Для режима COLLECTION необходимо указать collectionId");
            }
            if (!movieRepository.existsByCollectionId(request.collectionId())) {
                throw new CollectionNotFoundException(request.collectionId());
            }
        }
    }

    private RoomSession findRoom(String code) {
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return roomRepository.findByPinCodeIgnoreCase(normalized)
                .orElseThrow(() -> new RoomNotFoundException(normalized));
    }

    private void refreshExpiration(RoomSession room) {
        if (room.getStatus() == RoomSessionStatus.ACTIVE && Instant.now().isAfter(room.getExpiresAt())) {
            room.setStatus(RoomSessionStatus.EXPIRED);
            roomRepository.save(room);
        }
    }

    private String generateUniquePin() {
        for (int attempt = 0; attempt < PIN_GENERATION_ATTEMPTS; attempt++) {
            String code = pinGenerator.generate();
            if (!roomRepository.existsByPinCodeIgnoreCase(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Не удалось сгенерировать уникальный PIN-код комнаты");
    }

    private List<String> normalizeGenres(List<String> genres) {
        if (genres == null) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String genre : genres) {
            if (genre != null && !genre.isBlank()) {
                unique.add(genre.trim().toLowerCase(Locale.forLanguageTag("ru")));
            }
        }
        return List.copyOf(unique);
    }

    private RoomResponse toRoomResponse(RoomSession room) {
        return new RoomResponse(
                room.getId(),
                room.getPinCode(),
                room.getHostUserId(),
                room.getDeckSource(),
                room.getCollectionId(),
                room.getGenreFilters(),
                room.getStatus(),
                room.getExpiresAt(),
                participantDtos(room.getId()),
                deckRepository.countBySessionId(room.getId()));
    }

    private List<RoomParticipantDto> participantDtos(UUID sessionId) {
        return participantDtos(participantRepository.findBySessionIdOrderByJoinedAtAsc(sessionId));
    }

    private List<RoomParticipantDto> participantDtos(List<SessionParticipant> participants) {
        List<UUID> userIds = participants.stream().map(SessionParticipant::getUserId).toList();
        Map<UUID, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return participants.stream()
                .map(participant -> {
                    User user = users.get(participant.getUserId());
                    return new RoomParticipantDto(
                            participant.getId(),
                            participant.getUserId(),
                            user == null ? "Пользователь" : user.getNickname(),
                            participant.getJoinedAt());
                })
                .toList();
    }

    private MovieDetailsDto movieDetails(long movieId) {
        CachedMovie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(movieId));
        return catalogMapper.toDetails(movie);
    }

    private String mediaUrl(CachedMovie movie) {
        return catalogMapper.toSummary(movie).posterUrl();
    }
}
