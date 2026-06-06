package com.gaetano.marvel.cinematic.universe.specification;


import com.gaetano.marvel.cinematic.universe.entity.Actor;
import org.springframework.data.jpa.domain.Specification;

public class ActorSpecifications {

    public static Specification<Actor> hasName(String name) {
        return (root, query, cb) ->
            name == null ? null : cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Actor> hasSurname(String surname) {
        return (root, query, cb) ->
            surname == null ? null : cb.like(cb.lower(root.get("surname")), "%" + surname.toLowerCase() + "%");
    }

    /** Usato da findOrCreate: confronto esatto per evitare falsi positivi con LIKE */
    public static Specification<Actor> hasExactFullName(String name, String surname) {
        return (root, query, cb) -> cb.and(
            cb.equal(cb.lower(root.get("name")), name.toLowerCase()),
            cb.equal(cb.lower(root.get("surname")), surname.toLowerCase())
        );
    }

    /** @deprecated Usa hasExactFullName per ricerche univoche, hasName+hasSurname per filtri */
    public static Specification<Actor> hasFullName(String name, String surname) {
        return Specification.where(hasName(name)).and(hasSurname(surname));
    }
}
