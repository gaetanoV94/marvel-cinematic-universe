package com.gaetano.marvel.cinematic.universe.service;

import com.gaetano.marvel.cinematic.universe.entity.MCUPhase;
import com.gaetano.marvel.cinematic.universe.exception.PhaseNotFoundException;
import com.gaetano.marvel.cinematic.universe.record.MCUPhaseRecord;
import com.gaetano.marvel.cinematic.universe.repository.MCUPhaseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MCUPhaseService {

    private final MCUPhaseRepository phaseRepository;

    public MCUPhaseService(MCUPhaseRepository phaseRepository) {
        this.phaseRepository = phaseRepository;
    }

    public MCUPhase getPhaseByName(String name) {
        return phaseRepository.findByName(name)
                .orElseThrow(() -> new PhaseNotFoundException("MCU Phase not found: " + name));
    }

    public List<MCUPhase> getAllPhases() {
        return phaseRepository.findAll();
    }

    // Accetta il DTO invece dell'entity grezza
    public MCUPhase createPhase(MCUPhaseRecord record) {
        MCUPhase phase = new MCUPhase();
        phase.setName(record.name());
        return phaseRepository.save(phase);
    }
}
