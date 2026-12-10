package com.movierec.platform.rooms.web;

import com.movierec.platform.rooms.dto.CreateRoomRequest;
import com.movierec.platform.rooms.dto.RoomDeckResponse;
import com.movierec.platform.rooms.dto.RoomResponse;
import com.movierec.platform.rooms.dto.RoomResultResponse;
import com.movierec.platform.rooms.dto.RoomStateResponse;
import com.movierec.platform.rooms.dto.VoteRequest;
import com.movierec.platform.rooms.dto.VoteResponse;
import com.movierec.platform.rooms.service.RoomSessionService;
import com.movierec.platform.security.CustomUserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
@Validated
public class RoomController {

    private static final String CODE_PATTERN = "{code:[A-Za-z0-9]{4,6}}";

    private final RoomSessionService roomSessionService;

    @PostMapping
    public ResponseEntity<RoomResponse> createRoom(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CreateRoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomSessionService.createRoom(principal.getId(), request));
    }

    @PostMapping("/" + CODE_PATTERN + "/join")
    public ResponseEntity<RoomResponse> joinRoom(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String code) {
        return ResponseEntity.ok(roomSessionService.joinRoom(principal.getId(), code));
    }

    @GetMapping("/" + CODE_PATTERN)
    public ResponseEntity<RoomStateResponse> getRoom(@PathVariable String code) {
        return ResponseEntity.ok(roomSessionService.getRoomState(code));
    }

    @GetMapping("/" + CODE_PATTERN + "/deck")
    public ResponseEntity<RoomDeckResponse> getDeck(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String code) {
        return ResponseEntity.ok(roomSessionService.getDeck(principal.getId(), code));
    }

    @PostMapping("/" + CODE_PATTERN + "/vote")
    public ResponseEntity<VoteResponse> vote(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String code,
            @Valid @RequestBody VoteRequest request) {
        return ResponseEntity.ok(roomSessionService.vote(principal.getId(), code, request));
    }

    @GetMapping("/" + CODE_PATTERN + "/result")
    public ResponseEntity<RoomResultResponse> getResult(@PathVariable String code) {
        return roomSessionService.getResult(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
