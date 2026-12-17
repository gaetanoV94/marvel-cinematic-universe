package com.gaetano.marvel.cinematic.universe.record.creation;

import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.record.response.ActorImageUploadGrantResponse;

import java.util.List;

public record MovieCreationResult(
        Movie movie,
        List<ActorImageUploadGrantResponse> actorImageGrants
) {
}
