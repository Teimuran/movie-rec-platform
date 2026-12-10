package com.movierec.platform.common.exception;

import com.movierec.platform.auth.exception.EmailAlreadyExistsException;
import com.movierec.platform.auth.exception.InvalidCredentialsException;
import com.movierec.platform.auth.exception.PasswordTooLongException;
import com.movierec.platform.catalog.exception.CollectionNotFoundException;
import com.movierec.platform.catalog.exception.MovieNotFoundException;
import com.movierec.platform.catalog.exception.PersonNotFoundException;
import com.movierec.platform.common.api.ApiError;
import com.movierec.platform.rooms.exception.DeckMovieMismatchException;
import com.movierec.platform.rooms.exception.DuplicateVoteException;
import com.movierec.platform.rooms.exception.InvalidRoomRequestException;
import com.movierec.platform.rooms.exception.RoomAccessDeniedException;
import com.movierec.platform.rooms.exception.RoomClosedException;
import com.movierec.platform.rooms.exception.RoomFullException;
import com.movierec.platform.rooms.exception.RoomNotFoundException;
import com.movierec.platform.tracking.exception.InvalidOnboardingGenresException;
import com.movierec.platform.tracking.exception.MovieNotInListException;
import com.movierec.platform.user.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex,
                                                     HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.merge(error.getField(), error.getDefaultMessage(), (first, ignored) -> first));

        ApiError body = ApiError.validation("Ошибка валидации", request.getRequestURI(), fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex,
                                                              HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                fieldErrors.put(violation.getPropertyPath().toString(), violation.getMessage()));

        ApiError body = ApiError.validation("Ошибка валидации", request.getRequestURI(), fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(PasswordTooLongException.class)
    public ResponseEntity<ApiError> handlePasswordTooLong(PasswordTooLongException ex,
                                                          HttpServletRequest request) {
        Map<String, String> fieldErrors = Map.of("password", ex.getMessage());
        ApiError body = ApiError.validation("Ошибка валидации", request.getRequestURI(), fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleEmailConflict(EmailAlreadyExistsException ex,
                                                        HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException ex,
                                                             HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ApiError> handleBadRequestParameter(Exception ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                "Некорректный или отсутствующий параметр запроса", request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMalformedBody(HttpMessageNotReadableException ex,
                                                        HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Тело запроса отсутствует или имеет неверный формат", request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                             HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "HTTP-метод не поддерживается", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(body);
    }

    @ExceptionHandler(MovieNotFoundException.class)
    public ResponseEntity<ApiError> handleMovieNotFound(MovieNotFoundException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "MOVIE_NOT_FOUND", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(CollectionNotFoundException.class)
    public ResponseEntity<ApiError> handleCollectionNotFound(CollectionNotFoundException ex,
                                                             HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "COLLECTION_NOT_FOUND", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<ApiError> handleRoomNotFound(RoomNotFoundException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(RoomClosedException.class)
    public ResponseEntity<ApiError> handleRoomClosed(RoomClosedException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.GONE, "ROOM_CLOSED", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.GONE).body(body);
    }

    @ExceptionHandler(RoomFullException.class)
    public ResponseEntity<ApiError> handleRoomFull(RoomFullException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.CONFLICT, "ROOM_FULL", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(RoomAccessDeniedException.class)
    public ResponseEntity<ApiError> handleRoomAccessDenied(RoomAccessDeniedException ex,
                                                           HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.FORBIDDEN, "ROOM_ACCESS_DENIED", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    @ExceptionHandler(DuplicateVoteException.class)
    public ResponseEntity<ApiError> handleDuplicateVote(DuplicateVoteException ex,
                                                        HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.CONFLICT, "DUPLICATE_VOTE", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(DeckMovieMismatchException.class)
    public ResponseEntity<ApiError> handleDeckMismatch(DeckMovieMismatchException ex,
                                                       HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "DECK_MOVIE_MISMATCH", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(InvalidRoomRequestException.class)
    public ResponseEntity<ApiError> handleInvalidRoomRequest(InvalidRoomRequestException ex,
                                                             HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "INVALID_ROOM_REQUEST", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> handleUserNotFound(UserNotFoundException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(InvalidOnboardingGenresException.class)
    public ResponseEntity<ApiError> handleInvalidGenres(InvalidOnboardingGenresException ex,
                                                        HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "INVALID_GENRES", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(MovieNotInListException.class)
    public ResponseEntity<ApiError> handleMovieNotInList(MovieNotInListException ex,
                                                         HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "MOVIE_NOT_IN_LIST", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(PersonNotFoundException.class)
    public ResponseEntity<ApiError> handlePersonNotFound(PersonNotFoundException ex,
                                                         HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "PERSON_NOT_FOUND", ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                "Запрошенный ресурс не найден", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ApiError body = ApiError.of(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Недостаточно прав для доступа к ресурсу", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception while processing {} {}", request.getMethod(), request.getRequestURI(), ex);
        ApiError body = ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Произошла непредвиденная ошибка", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
