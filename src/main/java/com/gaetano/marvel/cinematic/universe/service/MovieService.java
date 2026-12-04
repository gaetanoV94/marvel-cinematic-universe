package com.gaetano.marvel.cinematic.universe.service;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.entity.Cast;
import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.exception.PhaseNotFoundException;
import com.gaetano.marvel.cinematic.universe.record.MovieRecord;
import com.gaetano.marvel.cinematic.universe.record.response.ActorResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.CastResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieDetailResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieSummaryResponseRecord;
import com.gaetano.marvel.cinematic.universe.repository.MCUPhaseRepository;
import com.gaetano.marvel.cinematic.universe.repository.MovieRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static com.gaetano.marvel.cinematic.universe.specification.MovieSpecifications.*;

@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final MCUPhaseRepository phaseRepository;
    private final ActorService actorService;
    private final MediaService mediaService;

    public MovieService(MovieRepository movieRepository, MCUPhaseRepository phaseRepository, ActorService actorService, MediaService mediaService) {
        this.movieRepository = movieRepository;
        this.phaseRepository = phaseRepository;
        this.actorService = actorService;
        this.mediaService = mediaService;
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
    public List<MovieSummaryResponseRecord> filterMovies(String title, String director, Long grossMin, Integer durationMin,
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
                .map(this::toSummaryRecord)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovieDetailResponseRecord getMovieDetails(Long movieId) {

        Movie movie = getMovieById(movieId);
        return toDetailRecord(movie);
    }

    private Movie getMovieById(Long movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Movie not found: " + movieId
                ));
    }

    @Transactional
    public String uploadPoster(Long movieId, MultipartFile file) throws IOException {

        Movie movie = getMovieById(movieId);

        String posterKey = mediaService.uploadPoster(movieId, file);

        movie.setPosterKey(posterKey);

        movieRepository.save(movie);

        return posterKey;
    }

    public ResponseBytes<GetObjectResponse> downloadPoster(Long movieId) {

        Movie movie = getMovieById(movieId);

        String posterKey = Optional.ofNullable(movie.getPosterKey())
                .filter(str -> !str.isBlank())
                .orElseThrow(() -> new EntityNotFoundException("Il film non contiene la locandina"));

        return mediaService.downloadPoster(posterKey);

    }

    private MovieSummaryResponseRecord toSummaryRecord(Movie movie) {

        return new MovieSummaryResponseRecord(
                movie.getId(),
                movie.getTitle(),
                movie.getReleaseYear(),
                movie.getDirector(),
                movie.getPhase() != null ? movie.getPhase().getName() : null
        );
    }

    private MovieDetailResponseRecord toDetailRecord(Movie movie) {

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

        return new MovieDetailResponseRecord(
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
                castRecord,
                movie.getPosterKey()
        );
    }
}
