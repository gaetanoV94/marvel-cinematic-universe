package com.gaetano.marvel.cinematic.universe.entity;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tv_show")
@NoArgsConstructor
@AllArgsConstructor
public class TVShow extends MCUProduct {

    @Column(name = "number_of_seasons")
    private int numberOfSeasons;

    @Column(name = "number_of_episodes")
    private int numberOfEpisodes;

    @JsonManagedReference
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Cast> cast = new ArrayList<>();

}
