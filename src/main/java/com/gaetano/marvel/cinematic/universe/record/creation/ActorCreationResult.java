package com.gaetano.marvel.cinematic.universe.record.creation;

import com.gaetano.marvel.cinematic.universe.entity.Actor;

public record ActorCreationResult(
        Actor actor,
        boolean created
) {
}
