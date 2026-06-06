package com.gaetano.marvel.cinematic.universe.repository;

import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MCUPhaseRepository extends JpaRepository<MCUPhase, Long> {
    
	Optional<MCUPhase> findByName(String name);

}
