package com.gaetano.marvel.cinematic.universe.entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "MCU_Phase")
public class MCUPhase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "phase_id")
    private Long id;

    @Column(name = "name", unique = true, nullable = false)
    private String name;

    // JsonIgnore: evita la serializzazione ricorsiva MCUPhase → MCUProduct → MCUPhase
    @JsonIgnore
    @OneToMany(mappedBy = "phase")
    private List<MCUProduct> products;

}
