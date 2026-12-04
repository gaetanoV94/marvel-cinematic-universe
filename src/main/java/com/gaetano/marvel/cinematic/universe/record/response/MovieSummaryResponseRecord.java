package com.gaetano.marvel.cinematic.universe.record.response;

public record MovieSummaryResponseRecord(
        Long id,
        String title,
        int releaseYear,
        String director,
        String phaseName
) {
}
