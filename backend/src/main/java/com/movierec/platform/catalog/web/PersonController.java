package com.movierec.platform.catalog.web;

import com.movierec.platform.catalog.dto.PersonDetailsDto;
import com.movierec.platform.catalog.dto.PersonMovieDto;
import com.movierec.platform.catalog.service.PersonService;
import com.movierec.platform.security.CustomUserPrincipal;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/persons")
@RequiredArgsConstructor
@Validated
public class PersonController {

    private final PersonService personService;

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<PersonDetailsDto> person(
            @PathVariable @Positive(message = "Идентификатор персоны должен быть положительным") long id) {
        return DegradedModeHeaders.ok(personService.getPerson(id));
    }

    @GetMapping("/{id:\\d+}/movies")
    public ResponseEntity<List<PersonMovieDto>> personMovies(
            @PathVariable @Positive(message = "Идентификатор персоны должен быть положительным") long id,
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        return DegradedModeHeaders.ok(personService.getPersonMovies(
                id, principal == null ? null : principal.getId()));
    }
}
