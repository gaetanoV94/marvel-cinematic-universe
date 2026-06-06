package com.gaetano.marvel.cinematic.universe.repository;

import com.gaetano.marvel.cinematic.universe.entity.TVShow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TVShowRepository extends JpaRepository<TVShow, Long>, JpaSpecificationExecutor<TVShow> {
}
