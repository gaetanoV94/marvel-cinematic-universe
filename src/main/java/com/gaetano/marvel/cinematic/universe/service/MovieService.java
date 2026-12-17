
package com.gaetano.marvel.cinematic.universe.service;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.entity.Cast;
import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.exception.PhaseNotFoundException;
import com.gaetano.marvel.cinematic.universe.record.CastRecord;
import com.gaetano.marvel.cinematic.universe.record.MovieRecord;
import com.gaetano.marvel.cinematic.universe.record.creation.ActorCreationResult;
import com.gaetano.marvel.cinematic.universe.record.creation.MovieCreationResult;
import com.gaetano.marvel.cinematic.universe.record.response.*;
import com.gaetano.marvel.cinematic.universe.repository.MCUPhaseRepository;
import com.gaetano.marvel.cinematic.universe.repository.MovieRepository;

import jakarta.persistence.EntityNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.function.Consumer;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static com.gaetano.marvel.cinematic.universe.specification.MovieSpecifications.*;

@Slf4j
@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final MCUPhaseRepository phaseRepository;
    private final ActorService actorService;
    private final MediaService mediaService;
    private final ActorImageUploadGrantService actorImageUploadGrantService;

    public MovieService(
            MovieRepository movieRepository,
            MCUPhaseRepository phaseRepository,
            ActorService actorService,
            MediaService mediaService, ActorImageUploadGrantService actorImageUploadGrantService
    ) {
        this.movieRepository = movieRepository;
        this.phaseRepository = phaseRepository;
        this.actorService = actorService;
        this.mediaService = mediaService;
        this.actorImageUploadGrantService = actorImageUploadGrantService;
    }

    // =========================
    // MOVIE
    // =========================

    @Transactional
    public MovieCreationResult saveMovie(MovieRecord movieRecord) {

        MCUPhase phase = phaseRepository.findByName(movieRecord.phaseName())
                .orElseThrow(() -> new PhaseNotFoundException(
                        "MCU Phase not found: " + movieRecord.phaseName()
                ));

        Movie movie = new Movie();
        movie.setTitle(movieRecord.title());
        movie.setDirector(movieRecord.director());
        movie.setBudget(movieRecord.budget());
        movie.setMetacriticMark(movieRecord.metacriticMark());
        movie.setRunningTime(movieRecord.runningTime());
        movie.setGross(movieRecord.gross());
        movie.setReleaseYear(movieRecord.releaseYear());
        movie.setPhase(phase);
        movie.setPlatform(movieRecord.platform());

        Movie savedMovie = movieRepository.save(movie);

        List<ActorImageUploadGrantResponse> actorImageGrants = new ArrayList<>();
        List<Cast> castList = new ArrayList<>();

        for (CastRecord castRecord : movieRecord.cast()) {

            ActorCreationResult result = actorService.findOrCreateWithStatus(
                    castRecord.actor().name(),
                    castRecord.actor().surname()
            );

            Actor actor = result.actor();

            if (result.created()) {
                ActorImageUploadGrantResponse grant =
                        actorImageUploadGrantService.createGrant(actor);

                actorImageGrants.add(grant);
            }

            Cast cast = new Cast();
            cast.setActor(actor);
            cast.setProduct(savedMovie);
            cast.setCharacter(castRecord.character());

            castList.add(cast);
        }

        savedMovie.getCast().addAll(castList);

        Movie saved = movieRepository.save(savedMovie);

        return new MovieCreationResult(saved, actorImageGrants);
    }

    @Transactional(readOnly = true)
    public List<MovieSummaryResponseRecord> filterMovies(
            String title,
            String director,
            Long grossMin,
            Integer durationMin,
            Integer durationMax,
            Long budgetMax,
            Double metacriticMin,
            String phase
    ) {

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

    // =========================
    // POSTER
    // =========================

    @Transactional
    public String uploadPoster(Long movieId, MultipartFile file) throws IOException {

        Movie movie = getMovieById(movieId);

        String oldPosterKey = movie.getPosterKey();

        String newPosterKey = mediaService.uploadPoster(movieId, file);

        registerMediaReplacement(
                oldPosterKey,
                newPosterKey,
                mediaService::deletePoster,
                "poster"
        );

        movie.setPosterKey(newPosterKey);
        movieRepository.save(movie);

        return newPosterKey;
    }

    public ResponseBytes<GetObjectResponse> downloadPoster(Long movieId) {

        Movie movie = getMovieById(movieId);

        String posterKey = Optional.ofNullable(movie.getPosterKey())
                .filter(key -> !key.isBlank())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Il film non contiene la locandina"
                ));

        return mediaService.downloadPoster(posterKey);
    }

    // =========================
    // TRAILER
    // =========================

    @Transactional
    public String uploadTrailer(Long movieId, MultipartFile file) throws IOException {

        Movie movie = getMovieById(movieId);

        String oldTrailerKey = movie.getTrailerKey();

        String newTrailerKey = mediaService.uploadTrailer(movieId, file);

        registerMediaReplacement(
                oldTrailerKey,
                newTrailerKey,
                mediaService::deleteTrailer,
                "trailer"
        );

        movie.setTrailerKey(newTrailerKey);
        movieRepository.save(movie);

        return newTrailerKey;
    }

    public HeadObjectResponse getTrailerMetadata(Long movieId) {

        String trailerKey = getTrailerKey(movieId);

        return mediaService.getTrailerMetadata(trailerKey);
    }

    public ResponseInputStream<GetObjectResponse> downloadTrailerRange(
            Long movieId,
            long start,
            long end
    ) {

        String trailerKey = getTrailerKey(movieId);

        return mediaService.downloadTrailerRange(trailerKey, start, end);
    }

    public ResponseInputStream<GetObjectResponse> downloadTrailerStream(Long movieId) {

        String trailerKey = getTrailerKey(movieId);

        return mediaService.downloadTrailerStream(trailerKey);
    }

    // =========================
    // PRIVATE MEDIA METHODS
    // =========================

    private String getTrailerKey(Long movieId) {

        Movie movie = getMovieById(movieId);

        return Optional.ofNullable(movie.getTrailerKey())
                .filter(key -> !key.isBlank())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Il film non contiene un trailer"
                ));
    }

    // =========================
    // RESPONSE MAPPERS
    // =========================

    private MovieSummaryResponseRecord toSummaryRecord(Movie movie) {

        return new MovieSummaryResponseRecord(
                movie.getId(),
                movie.getTitle(),
                movie.getReleaseYear(),
                movie.getDirector(),
                movie.getPhase() != null
                        ? movie.getPhase().getName()
                        : null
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
                movie.getPhase() != null
                        ? movie.getPhase().getName()
                        : null,
                castRecord,
                movie.getPosterKey(),
                movie.getTrailerKey()
        );
    }

    private void registerMediaReplacement(
            String oldKey,
            String newKey,
            Consumer<String> deleteMedia,
            String mediaType
    ) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        // La transazione è stata confermata:
                        // possiamo eliminare il vecchio file.

                        if (oldKey == null || oldKey.isBlank()) {
                            return;
                        }

                        try {

                            deleteMedia.accept(oldKey);

                        } catch (RuntimeException e) {

                            log.error(
                                    "Errore durante l'eliminazione del vecchio {}: {}",
                                    mediaType,
                                    oldKey,
                                    e
                            );
                        }
                    }

                    @Override
                    public void afterCompletion(int status) {

                        if (status == TransactionSynchronization.STATUS_COMMITTED) {
                            return;
                        }

                        if (status == TransactionSynchronization.STATUS_UNKNOWN) {

                            log.error(
                                    "Stato della transazione sconosciuto: impossibile stabilire "
                                            + "se eliminare il nuovo {}: {}",
                                    mediaType,
                                    newKey
                            );

                            return;
                        }

                        if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {

                            try {

                                deleteMedia.accept(newKey);

                            } catch (RuntimeException e) {

                                log.error(
                                        "Errore durante l'eliminazione del nuovo {} dopo rollback: {}",
                                        mediaType,
                                        newKey,
                                        e
                                );
                            }
                        }
                    }
                }
        );
    }
}
