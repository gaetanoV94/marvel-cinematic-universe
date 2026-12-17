
package com.gaetano.marvel.cinematic.universe.controller;

import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.record.MovieRecord;
import com.gaetano.marvel.cinematic.universe.record.creation.MovieCreationResult;
import com.gaetano.marvel.cinematic.universe.record.response.MovieDetailResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieSummaryResponseRecord;
import com.gaetano.marvel.cinematic.universe.service.MovieService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private static final Pattern RANGE_PATTERN =
            Pattern.compile("^(\\d*)-(\\d*)$");

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    private record ByteRange(long start, long end) {
    }

    private static class RangeNotSatisfiableException extends RuntimeException {
    }

    // =========================
    // MOVIE
    // =========================

    @PostMapping
    public ResponseEntity<MovieCreationResult> createMovie(
            @RequestBody MovieRecord movieRecord
    ) {

        MovieCreationResult result = movieService.saveMovie(movieRecord);

        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/filter")
    public List<MovieSummaryResponseRecord> filter(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String director,
            @RequestParam(required = false) Long grossMin,
            @RequestParam(required = false) Integer durationMin,
            @RequestParam(required = false) Integer durationMax,
            @RequestParam(required = false) Long budgetMax,
            @RequestParam(required = false) Double metacriticMin,
            @RequestParam(required = false) String phase
    ) {

        return movieService.filterMovies(
                title,
                director,
                grossMin,
                durationMin,
                durationMax,
                budgetMax,
                metacriticMin,
                phase
        );
    }

    @GetMapping("/{movieId}")
    public ResponseEntity<MovieDetailResponseRecord> getMovie(
            @PathVariable Long movieId
    ) {

        MovieDetailResponseRecord detailResponseRecord =
                movieService.getMovieDetails(movieId);

        return ResponseEntity.ok(detailResponseRecord);
    }

    // =========================
    // POSTER
    // =========================

    @PostMapping(
            value = "/{movieId}/poster",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> uploadPoster(
            @PathVariable Long movieId,
            @RequestPart("file") MultipartFile file
    ) throws IOException {

        String posterKey = movieService.uploadPoster(movieId, file);

        return ResponseEntity.ok(posterKey);
    }

    @GetMapping("/{movieId}/poster")
    public ResponseEntity<byte[]> downloadPoster(
            @PathVariable Long movieId
    ) {

        ResponseBytes<GetObjectResponse> response =
                movieService.downloadPoster(movieId);

        byte[] bytes = response.asByteArray();

        String contentType = response.response().contentType();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(bytes);
    }

    // =========================
    // TRAILER
    // =========================

    @PostMapping(
            value = "/{movieId}/trailer",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> uploadTrailer(
            @PathVariable Long movieId,
            @RequestPart("file") MultipartFile file
    ) throws IOException {

        String trailerKey = movieService.uploadTrailer(movieId, file);

        return ResponseEntity.ok(trailerKey);
    }

    @GetMapping("/{movieId}/trailer")
    public ResponseEntity<StreamingResponseBody> downloadTrailer(
            @PathVariable Long movieId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String range
    ) {

        // Recupera i metadati del trailer da Garage S3
        HeadObjectResponse metadata =
                movieService.getTrailerMetadata(movieId);

        long fileSize = metadata.contentLength();

        String contentType = Optional.ofNullable(metadata.contentType())
                .filter(type -> !type.isBlank())
                .orElse("video/mp4");

        // Prepara gli header HTTP comuni
        HttpHeaders headers = new HttpHeaders();

        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.setContentType(MediaType.parseMediaType(contentType));

        // Analizza l'eventuale header Range
        ByteRange byteRange;

        try {
            byteRange = parseRange(range, fileSize);

        } catch (RangeNotSatisfiableException e) {

            return ResponseEntity
                    .status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .headers(headers)
                    .header(
                            HttpHeaders.CONTENT_RANGE,
                            "bytes */" + fileSize
                    )
                    .build();
        }

        // Determina l'intervallo da restituire
        boolean partialContent = byteRange != null;

        long start = partialContent ? byteRange.start() : 0;
        long end = partialContent ? byteRange.end() : fileSize - 1;

        long contentLength = partialContent
                ? end - start + 1
                : fileSize;

        headers.setContentLength(contentLength);

        // Aggiunge Content-Range solamente per le risposte parziali
        if (partialContent) {
            headers.set(
                    HttpHeaders.CONTENT_RANGE,
                    "bytes " + start + "-" + end + "/" + fileSize
            );
        }

        // Le variabili utilizzate nella lambda devono essere final
        final long rangeStart = start;
        final long rangeEnd = end;

        // Crea il flusso di risposta
        StreamingResponseBody responseBody = outputStream -> {

            ResponseInputStream<GetObjectResponse> input =
                    partialContent
                            ? movieService.downloadTrailerRange(
                            movieId,
                            rangeStart,
                            rangeEnd
                    )
                            : movieService.downloadTrailerStream(movieId);

            try (input) {
                input.transferTo(outputStream);
            }
        };

        // Restituisce 206 per un intervallo valido, altrimenti 200
        return ResponseEntity
                .status(partialContent
                        ? HttpStatus.PARTIAL_CONTENT
                        : HttpStatus.OK)
                .headers(headers)
                .body(responseBody);
    }

    // =========================
    // RANGE PARSING
    // =========================

    private ByteRange parseRange(String rangeHeader, long fileSize) {

        if (rangeHeader == null) {
            return null;
        }

        rangeHeader = rangeHeader.trim();

        if (!rangeHeader.startsWith("bytes=")) {
            return null;
        }

        String rangeValue = rangeHeader.substring(6);

        // Non supportiamo intervalli multipli
        if (rangeValue.contains(",")) {
            return null;
        }

        Matcher matcher = RANGE_PATTERN.matcher(rangeValue);

        if (!matcher.matches()) {
            return null;
        }

        String startValue = matcher.group(1);
        String endValue = matcher.group(2);

        // Un intervallo senza estremi non è valido
        if (startValue.isBlank() && endValue.isBlank()) {
            return null;
        }

        try {

            // Range a suffisso: bytes=-500
            if (startValue.isBlank()) {

                long suffixLength = Long.parseLong(endValue);

                if (suffixLength <= 0 || fileSize == 0) {
                    throw new RangeNotSatisfiableException();
                }

                long start = Math.max(0, fileSize - suffixLength);

                return new ByteRange(start, fileSize - 1);
            }

            // Range normale: bytes=100-500
            // Range aperto: bytes=100-
            long start = Long.parseLong(startValue);

            long end = endValue.isBlank()
                    ? fileSize - 1
                    : Long.parseLong(endValue);

            if (fileSize == 0 || start >= fileSize || end < start) {
                throw new RangeNotSatisfiableException();
            }

            // Se end supera la dimensione del file, viene limitato
            end = Math.min(end, fileSize - 1);

            return new ByteRange(start, end);

        } catch (NumberFormatException e) {

            // Un valore numerico non rappresentabile viene ignorato
            return null;
        }
    }
}
