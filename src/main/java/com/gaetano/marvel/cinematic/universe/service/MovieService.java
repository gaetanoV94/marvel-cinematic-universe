package com.gaetano.marvel.cinematic.universe.service;

import java.util.List;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.entity.Cast;
import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.exception.PhaseNotFoundException;
import com.gaetano.marvel.cinematic.universe.record.MovieRecord;
import com.gaetano.marvel.cinematic.universe.record.response.ActorResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.CastResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieResponseRecord;
import com.gaetano.marvel.cinematic.universe.repository.MCUPhaseRepository;
import com.gaetano.marvel.cinematic.universe.repository.MovieRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.gaetano.marvel.cinematic.universe.specification.MovieSpecifications.*;
@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final MCUPhaseRepository phaseRepository;
    private final ActorService actorService;

    public MovieService(MovieRepository movieRepository, MCUPhaseRepository phaseRepository, ActorService actorService) {
        this.movieRepository = movieRepository;
        this.phaseRepository = phaseRepository;
        this.actorService = actorService;
    }

    @Transactional
    public Movie saveMovie(MovieRecord record) {
        MCUPhase phase = phaseRepository.findByName(record.phaseName())
                .orElseThrow(() -> new PhaseNotFoundException("MCU Phase not found: " + record.phaseName()));

        // 1. Salva il Movie senza cast prima, per avere l'ID generato
        Movie movie = new Movie();
        movie.setTitle(record.title());
        movie.setDirector(record.director());
        movie.setBudget(record.budget());
        movie.setMetacriticMark(record.metacriticMark());
        movie.setRunningTime(record.runningTime());
        movie.setGross(record.gross());
        movie.setReleaseYear(record.releaseYear());
        movie.setPhase(phase);
        movie.setPlatform(record.platform());
        Movie savedMovie = movieRepository.save(movie);

        // 2. Ora costruisci i Cast con il Movie già persistito
        List<Cast> castList = record.cast().stream().map(castRecord -> {
            Actor actor = actorService.findOrCreate(
                    castRecord.actor().name(),
                    castRecord.actor().surname()
            );
            Cast cast = new Cast();
            cast.setActor(actor);
            cast.setProduct(savedMovie);   // usa l'istanza già gestita da Hibernate
            cast.setCharacter(castRecord.character());
            return cast;
        }).toList();

        savedMovie.getCast().addAll(castList);
        return movieRepository.save(savedMovie);
    }
    @Transactional(readOnly = true)
    public List<MovieResponseRecord> filterMovies(String title, String director, Long grossMin, Integer durationMin,
                                    Integer durationMax, Long budgetMax, Double metacriticMin, String phase) {
        Specification<Movie> spec = Specification
                .where(hasTitle(title))
                .and(hasDirector(director))
                .and(hasGrossGreaterThan(grossMin))
                .and(hasRunningTimeBetween(durationMin, durationMax))
                .and(hasBudgetLessThan(budgetMax))
                .and(hasMetacriticMarkGreaterThan(metacriticMin))
                .and(isInPhase(phase));

        return movieRepository.findAll(spec)
                .stream()
                .map(this::toRecord)
                .toList();
    }

    private MovieResponseRecord toRecord(Movie movie) {
        List<CastResponseRecord> castRecord = movie.getCast()
                .stream()
                .map(c -> new CastResponseRecord(
                        c.getId(),
                        new ActorResponseRecord(
                                c.getActor().getId(),
                                c.getActor().getName(),
                                c.getActor().getSurname()
                        ),
                        c.getCharacter()
                ))
                .toList();

        return new MovieResponseRecord(
                movie.getId(),
                movie.getTitle(),
                movie.getReleaseYear(),
                movie.getDirector(),
                movie.getPlatform(),
                movie.getBudget(),
                movie.getMetacriticMark(),
                movie.getRunningTime(),
                movie.getGross(),
                movie.getPhase() != null ? movie.getPhase().getName() : null,
                castRecord
        );
    }
}
