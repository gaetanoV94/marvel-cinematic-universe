package com.gaetano.marvel.cinematic.universe.record.response;

import com.gaetano.marvel.cinematic.universe.record.CastRecord;

import java.util.List;

public record MovieResponseRecord(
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
        List<CastResponseRecord> cast
) {}
