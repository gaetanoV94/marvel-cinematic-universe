package com.gaetano.marvel.cinematic.universe.service;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.entity.ActorImageUploadGrant;
import com.gaetano.marvel.cinematic.universe.exception.ActorImageUploadGrantException;
import com.gaetano.marvel.cinematic.universe.record.response.ActorImageUploadGrantResponse;
import com.gaetano.marvel.cinematic.universe.repository.ActorImageUploadGrantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class ActorImageUploadGrantService {

    private static final int TOKEN_BYTES = 32;
    private static final long GRANT_DURATION_MINUTES = 30;
    private static final long ABSOLUTE_GRANT_DURATION_HOURS = 24;

    private final ActorImageUploadGrantRepository actorImageUploadGrantRepository;
    private final ActorService actorService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public ActorImageUploadGrantResponse createGrant(Actor actor) {

        if (actor == null || actor.getId() == null) {
            throw new IllegalArgumentException("Actor must be persisted");
        }

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        Instant now = Instant.now();

        Instant expiresAt = now.plusSeconds(GRANT_DURATION_MINUTES * 60);

        Instant absoluteExpiresAt = now.plusSeconds(
                ABSOLUTE_GRANT_DURATION_HOURS * 60 * 60
        );

        ActorImageUploadGrant grant = actorImageUploadGrantRepository
                .findById(actor.getId())
                .orElseGet(ActorImageUploadGrant::new);

        grant.setActor(actor);
        grant.setTokenHash(hashToken(token));
        grant.setExpiresAt(expiresAt);
        grant.setAbsoluteExpiresAt(absoluteExpiresAt);

        actorImageUploadGrantRepository.save(grant);

        return new ActorImageUploadGrantResponse(
                actor.getId(),
                actor.getName(),
                actor.getSurname(),
                token,
                expiresAt
        );
    }

    @Transactional
    public ActorImageUploadGrantResponse renewGrant(
            Long actorId,
            String token
    ) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Upload token is required");
        }

        String tokenHash = hashToken(token);

        ActorImageUploadGrant grant = actorImageUploadGrantRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new ActorImageUploadGrantException(
                        "Invalid or already used upload token",
                        HttpStatus.FORBIDDEN
                ));

        if (!grant.getActorId().equals(actorId)) {
            throw new ActorImageUploadGrantException(
                    "Upload token does not belong to this actor",
                    HttpStatus.FORBIDDEN
            );
        }

        Instant now = Instant.now();

        if (grant.getExpiresAt().isAfter(now)) {
            throw new ActorImageUploadGrantException(
                    "Upload token has not expired yet",
                    HttpStatus.CONFLICT
            );
        }

        if (!grant.getAbsoluteExpiresAt().isAfter(now)) {
            throw new ActorImageUploadGrantException(
                    "Upload grant has expired permanently",
                    HttpStatus.GONE
            );
        }

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);

        String newToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        Instant newExpiresAt = now.plusSeconds(GRANT_DURATION_MINUTES * 60);

        if (newExpiresAt.isAfter(grant.getAbsoluteExpiresAt())) {
            newExpiresAt = grant.getAbsoluteExpiresAt();
        }

        grant.setTokenHash(hashToken(newToken));
        grant.setExpiresAt(newExpiresAt);

        actorImageUploadGrantRepository.save(grant);

        Actor actor = grant.getActor();

        return new ActorImageUploadGrantResponse(
                actor.getId(),
                actor.getName(),
                actor.getSurname(),
                newToken,
                newExpiresAt
        );
    }



    @Transactional
    public void uploadActorImage(
            Long actorId,
            String token,
            MultipartFile file
    ) throws IOException {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Upload token is required");
        }

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }

        String tokenHash = hashToken(token);

        ActorImageUploadGrant grant = actorImageUploadGrantRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() ->
                        new ActorImageUploadGrantException(
                                "Invalid or already used upload token",
                                HttpStatus.FORBIDDEN
                        )
                );

        if (!grant.getActorId().equals(actorId)) throw new ActorImageUploadGrantException(
                "Upload token does not belong to this actor",
                HttpStatus.FORBIDDEN
        );

        if (!grant.getExpiresAt().isAfter(Instant.now())) {
            throw new ActorImageUploadGrantException(
                    "Upload token has expired",
                    HttpStatus.GONE
            );
        }

        actorService.uploadActorImage(actorId, file);

        actorImageUploadGrantRepository.delete(grant);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm not available",
                    e
            );
        }
    }
}
