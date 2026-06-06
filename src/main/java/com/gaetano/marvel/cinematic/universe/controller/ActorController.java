package com.gaetano.marvel.cinematic.universe.controller;


import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.service.ActorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actors")
public class ActorController {

    private final ActorService actorService;

    public ActorController(ActorService actorService) {
        this.actorService = actorService;
    }

    @GetMapping("/filter")
    public ResponseEntity<List<Actor>> filter(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String surname
    ) {
        return ResponseEntity.ok(actorService.filterActors(name, surname));
    }
}
