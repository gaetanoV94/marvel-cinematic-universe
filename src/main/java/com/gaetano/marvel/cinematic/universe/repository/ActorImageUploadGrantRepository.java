package com.gaetano.marvel.cinematic.universe.repository;

import com.gaetano.marvel.cinematic.universe.entity.ActorImageUploadGrant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ActorImageUploadGrantRepository extends JpaRepository<ActorImageUploadGrant, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT grant
            FROM ActorImageUploadGrant grant
            WHERE grant.tokenHash = :tokenHash
            """)
    Optional<ActorImageUploadGrant> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
}
