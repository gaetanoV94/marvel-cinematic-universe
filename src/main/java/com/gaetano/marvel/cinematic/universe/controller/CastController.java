package com.gaetano.marvel.cinematic.universe.controller;


import com.gaetano.marvel.cinematic.universe.entity.Cast;
import com.gaetano.marvel.cinematic.universe.service.CastService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cast")
public class CastController {

    private final CastService castService;

    public CastController(CastService castService) {
        this.castService = castService;
    }

    @GetMapping("/filter")
    public ResponseEntity<List<Cast>> filter(
        @RequestParam(required = false) String actorName,
        @RequestParam(required = false) String actorSurname,
        @RequestParam(required = false) String character,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String phase
    ) {
        return ResponseEntity.ok(
            castService.filterCast(actorName, actorSurname, character, title, phase)
        );
    }
}
