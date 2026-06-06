package com.gaetano.marvel.cinematic.universe.controller;

import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.record.MCUPhaseRecord;
import com.gaetano.marvel.cinematic.universe.service.MCUPhaseService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/phases")
public class MCUPhaseController {

    private final MCUPhaseService phaseService;

    public MCUPhaseController(MCUPhaseService phaseService) {
        this.phaseService = phaseService;
    }

    @GetMapping
    public ResponseEntity<List<MCUPhase>> getAll() {
        return ResponseEntity.ok(phaseService.getAllPhases());
    }

    // Ora accetta MCUPhaseRecord invece dell'entity, prevenendo manipolazioni indesiderate
    @PostMapping
    public ResponseEntity<MCUPhase> create(@RequestBody MCUPhaseRecord record) {
        return ResponseEntity.status(201).body(phaseService.createPhase(record));
    }

    @GetMapping("/{name}")
    public ResponseEntity<MCUPhase> getByName(@PathVariable String name) {
        return ResponseEntity.ok(phaseService.getPhaseByName(name));
    }
}
