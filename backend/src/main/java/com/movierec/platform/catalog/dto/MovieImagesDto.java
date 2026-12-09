package com.movierec.platform.catalog.dto;

import java.util.List;

public record MovieImagesDto(
        Long movieId,
        List<BackdropImageDto> backdrops
) {

    public MovieImagesDto {
        backdrops = backdrops == null ? List.of() : List.copyOf(backdrops);
    }
}
