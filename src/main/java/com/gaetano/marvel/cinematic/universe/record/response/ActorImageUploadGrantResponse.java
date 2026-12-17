
package com.gaetano.marvel.cinematic.universe.record.response;

import java.time.Instant;

public record ActorImageUploadGrantResponse(
        Long actorId,
        String actorName,
        String actorSurname,
        String token,
        Instant expiresAt
) {
}
