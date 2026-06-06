package com.gaetano.marvel.cinematic.universe.repository;

import com.gaetano.marvel.cinematic.universe.entity.Cast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CastRepository extends JpaRepository<Cast, Long>, JpaSpecificationExecutor<Cast> {
}
