package com.movierec.platform.catalog.web;

import com.movierec.platform.catalog.dto.CollectionDto;
import com.movierec.platform.catalog.service.MovieCatalogService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/collections")
@RequiredArgsConstructor
@Validated
public class CollectionController {

    private final MovieCatalogService catalogService;

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<CollectionDto> collection(
            @PathVariable @Positive(message = "Идентификатор подборки должен быть положительным") long id) {
        return ResponseEntity.ok(catalogService.getCollection(id));
    }
}
