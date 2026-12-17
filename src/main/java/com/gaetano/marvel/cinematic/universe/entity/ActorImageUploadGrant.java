package com.gaetano.marvel.cinematic.universe.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "actor_image_upload_grant")
@Getter
@Setter
@NoArgsConstructor
public class ActorImageUploadGrant {

    @Id
    @Column(name = "actor_id")
    private Long actorId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "actor_id")
    private Actor actor;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "absolute_expires_at", nullable = false)
    private Instant absoluteExpiresAt;
}
