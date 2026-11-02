package com.gaetano.marvel.cinematic.universe.record;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO per la creazione di una MCUPhase.
 * Sostituisce l'entity diretta nel @RequestBody di MCUPhaseController.
 */
public record MCUPhaseRecord(
    @NotBlank(message = "Il nome della fase non può essere vuoto")
    String name
) {}
