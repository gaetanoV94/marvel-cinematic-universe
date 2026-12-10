package com.gaetano.marvel.cinematic.universe.entity;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "movie")
@NoArgsConstructor
@AllArgsConstructor
public class Movie extends MCUProduct {

    @Column(name = "running_time")
    private int runningTime;

    @Column(name = "gross")
    private long gross;

    @JsonManagedReference
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Cast> cast = new ArrayList<>();

    @Column(name = "poster_key")
    private String posterKey;

    @Column(name = "trailer_key")
    private String trailerKey;
}
