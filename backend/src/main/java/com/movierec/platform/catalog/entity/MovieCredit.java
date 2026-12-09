package com.movierec.platform.catalog.entity;

import com.movierec.platform.catalog.dto.CrewDataDto;
import com.movierec.platform.catalog.dto.FullCastMemberDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 1-to-1 vertical split of {{@code cached_movies}}. Full cast and crew payloads
 * are JSONB columns eligible for PostgreSQL TOAST compression.
 */
@Entity
@Table(name = "movie_credits")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovieCredit {

    @Id
    @Column(name = "movie_id")
    private Long movieId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cast_data", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<FullCastMemberDto> castData = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "crew_data", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private CrewDataDto crewData = CrewDataDto.empty();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
