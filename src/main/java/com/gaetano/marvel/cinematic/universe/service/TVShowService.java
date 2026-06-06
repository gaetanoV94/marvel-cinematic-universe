package com.gaetano.marvel.cinematic.universe.service;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.entity.Cast;
import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.entity.TVShow;
import com.gaetano.marvel.cinematic.universe.exception.PhaseNotFoundException;
import com.gaetano.marvel.cinematic.universe.record.TVShowRecord;
import com.gaetano.marvel.cinematic.universe.repository.MCUPhaseRepository;
import com.gaetano.marvel.cinematic.universe.repository.TVShowRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.gaetano.marvel.cinematic.universe.specification.TVShowSpecifications.*;

@Service
public class TVShowService {

    private final TVShowRepository tvShowRepository;
    private final MCUPhaseRepository phaseRepository;
    private final ActorService actorService;

    public TVShowService(TVShowRepository tvShowRepository, MCUPhaseRepository phaseRepository, ActorService actorService) {
        this.tvShowRepository = tvShowRepository;
        this.phaseRepository = phaseRepository;
        this.actorService = actorService;
    }

    @Transactional
    public TVShow saveTVShow(TVShowRecord record) {
        MCUPhase phase = phaseRepository.findByName(record.phaseName())
                .orElseThrow(() -> new PhaseNotFoundException("MCU Phase not found: " + record.phaseName()));

        // 1. Salva il TVShow senza cast prima, per avere l'ID generato
        TVShow show = new TVShow();
        show.setTitle(record.title());
        show.setDirector(record.director());
        show.setBudget(record.budget());
        show.setMetacriticMark(record.metacriticMark());
        show.setNumberOfSeasons(record.numberOfSeasons());
        show.setNumberOfEpisodes(record.numberOfEpisodes());
        show.setReleaseYear(record.releaseYear());
        show.setPlatform(record.platform());
        show.setPhase(phase);
        TVShow savedShow = tvShowRepository.save(show);

        // 2. Ora costruisci i Cast con il TVShow già persistito
        List<Cast> castList = record.cast().stream().map(castRecord -> {
            Actor actor = actorService.findOrCreate(
                    castRecord.actor().name(),
                    castRecord.actor().surname()
            );
            Cast cast = new Cast();
            cast.setActor(actor);
            cast.setProduct(savedShow);   // usa l'istanza già gestita da Hibernate
            cast.setCharacter(castRecord.character());
            return cast;
        }).toList();

        savedShow.getCast().addAll(castList);
        return tvShowRepository.save(savedShow);
    }

    public List<TVShow> filterTVShows(String title, String director, String platform, Long budgetMax,
                                      Integer minEpisodes, Double metacriticMin, String phase) {

        Specification<TVShow> spec = Specification
                .where(hasTitle(title))
                .and(hasDirector(director))
                .and(hasPlatform(platform))
                .and(hasBudgetLessThan(budgetMax))
                .and(hasEpisodesGreaterThan(minEpisodes))
                .and(hasMetacriticMarkGreaterThan(metacriticMin))
                .and(isInPhase(phase));

        return tvShowRepository.findAll(spec);
    }
}
