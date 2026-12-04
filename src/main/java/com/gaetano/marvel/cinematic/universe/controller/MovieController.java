package com.gaetano.marvel.cinematic.universe.controller;


import com.gaetano.marvel.cinematic.universe.entity.Movie;
import com.gaetano.marvel.cinematic.universe.record.MovieRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieDetailResponseRecord;
import com.gaetano.marvel.cinematic.universe.record.response.MovieSummaryResponseRecord;
import com.gaetano.marvel.cinematic.universe.service.MovieService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @PostMapping
    public ResponseEntity<Movie> createMovie(@RequestBody MovieRecord record) {
        Movie saved = movieService.saveMovie(record);
        return ResponseEntity.status(201).body(saved);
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
        return movieService.filterMovies(title, director, grossMin, durationMin, durationMax, budgetMax, metacriticMin, phase);
    }

    @GetMapping("/{movieId}")
    public ResponseEntity<MovieDetailResponseRecord> getMovie(@PathVariable Long movieId) {
        MovieDetailResponseRecord detailResponseRecord = movieService.getMovieDetails(movieId);
        return ResponseEntity.ok(detailResponseRecord);
    }

    @PostMapping(value = "/{movieId}/poster",
                consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadPoster(
            @PathVariable Long movieId,
            @RequestPart("file") MultipartFile file
    ) throws IOException {
        String posterKey = movieService.uploadPoster(movieId, file);
        return ResponseEntity.ok(posterKey);
    }

    @GetMapping("/{movieId}/poster")
    public ResponseEntity<byte[]> downloadPoster(@PathVariable Long movieId) {

        ResponseBytes<GetObjectResponse> response = movieService.downloadPoster(movieId);

        byte[] bytes = response.asByteArray();
        String contentType = response.response().contentType();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType)).body(bytes);
    }

}
