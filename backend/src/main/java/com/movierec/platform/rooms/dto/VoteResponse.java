package com.movierec.platform.rooms.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.movierec.platform.catalog.dto.MovieDetailsDto;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record VoteResponse(
        boolean voteRecorded,
        boolean matchAchieved,
        MovieDetailsDto matchedMovie
) {
}
