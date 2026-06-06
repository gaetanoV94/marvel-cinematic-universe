package com.gaetano.marvel.cinematic.universe.service;

import java.util.List;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.repository.ActorRepository;
import com.gaetano.marvel.cinematic.universe.specification.ActorSpecifications;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActorService {

    @Autowired
    private final ActorRepository actorRepository;

    public ActorService(ActorRepository actorRepository) {
        this.actorRepository = actorRepository;
    }

    @Transactional
    public Actor findOrCreate(String name, String surname) {
        return actorRepository.findOne(ActorSpecifications.hasExactFullName(name, surname))
                .orElseGet(() -> {
                    Actor actor = new Actor();
                    actor.setName(name);
                    actor.setSurname(surname);
                    return actorRepository.save(actor);
                });
    }
    
    public List<Actor> filterActors(String name, String surname) {
        return actorRepository.findAll(
            Specification.where(ActorSpecifications.hasName(name)).and(ActorSpecifications.hasSurname(surname))
        );
    }
}
