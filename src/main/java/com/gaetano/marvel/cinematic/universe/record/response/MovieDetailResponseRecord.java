package com.gaetano.marvel.cinematic.universe.record.response;

import java.util.List;

public record MovieDetailResponseRecord(
        Long id,
        String title,
        int releaseYear,
        String director,
        String platform,
        long budget,
        double metacriticMark,
        int runningTime,
        long gross,
        String phaseName,
        List<CastResponseRecord> cast,
        String posterKey,
        String trailerKey
) {}
