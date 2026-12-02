package com.gaetano.marvel.cinematic.universe.record.response;

public record CastResponseRecord(
        Long id,
        ActorResponseRecord actor,
        String character
) {}
