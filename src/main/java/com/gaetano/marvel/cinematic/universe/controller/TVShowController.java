package com.gaetano.marvel.cinematic.universe.controller;


import com.gaetano.marvel.cinematic.universe.entity.TVShow;
import com.gaetano.marvel.cinematic.universe.record.TVShowRecord;
import com.gaetano.marvel.cinematic.universe.service.TVShowService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tvshows")
public class TVShowController {

    private final TVShowService tvShowService;

    public TVShowController(TVShowService tvShowService) {
        this.tvShowService = tvShowService;
    }

    @PostMapping
    public ResponseEntity<TVShow> createTVShow(@RequestBody TVShowRecord record) {
        return ResponseEntity.status(201).body(tvShowService.saveTVShow(record));
    }

    @GetMapping("/filter")
    public ResponseEntity<List<TVShow>> filter(
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String director,
        @RequestParam(required = false) String platform,
        @RequestParam(required = false) Long budgetMax,
        @RequestParam(required = false) Integer minEpisodes,
        @RequestParam(required = false) Double metacriticMin,
        @RequestParam(required = false) String phase
    ) {
        return ResponseEntity.ok(
            tvShowService.filterTVShows(title, director, platform, budgetMax, minEpisodes, metacriticMin, phase)
        );
    }
}
