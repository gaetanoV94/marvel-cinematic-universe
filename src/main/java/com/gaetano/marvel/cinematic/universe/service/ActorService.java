package com.gaetano.marvel.cinematic.universe.service;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.record.creation.ActorCreationResult;
import com.gaetano.marvel.cinematic.universe.repository.ActorRepository;
import com.gaetano.marvel.cinematic.universe.specification.ActorSpecifications;

import jakarta.persistence.EntityNotFoundException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

@Service
@Slf4j
public class ActorService {

    private final ActorRepository actorRepository;
    private final MediaService mediaService;

    public ActorService(
            ActorRepository actorRepository,
            MediaService mediaService
    ) {
        this.actorRepository = actorRepository;
        this.mediaService = mediaService;
    }

    @Transactional
    public Actor findOrCreate(String name, String surname) {
        return findOrCreateWithStatus(name, surname).actor();
    }

    @Transactional
    public ActorCreationResult findOrCreateWithStatus(
            String name,
            String surname
    ) {
        return actorRepository.findOne(
                        ActorSpecifications.hasExactFullName(name, surname)
                ).map(actor -> new ActorCreationResult(actor, false))
                .orElseGet(() -> {
                    Actor actor = new Actor();
                    actor.setName(name);
                    actor.setSurname(surname);

                    Actor savedActor = actorRepository.save(actor);

                    return new ActorCreationResult(savedActor, true);
                });
    }

    public List<Actor> filterActors(String name, String surname) {
        return actorRepository.findAll(
                Specification.where(ActorSpecifications.hasName(name))
                        .and(ActorSpecifications.hasSurname(surname))
        );
    }

    @Transactional
    public String uploadActorImage(Long actorId, MultipartFile file) throws IOException {

        Actor actor = getActorById(actorId);

        String oldImageKey = actor.getImageKey();

        String newImageKey = mediaService.uploadActorImage(actorId, file);

        registerMediaReplacement(
                oldImageKey,
                newImageKey,
                mediaService::deleteActorImage,
                "immagine attore"
        );

        actor.setImageKey(newImageKey);
        actorRepository.save(actor);

        return newImageKey;
    }

    public ResponseBytes<GetObjectResponse> downloadActorImage(Long actorId) {

        Actor actor = getActorById(actorId);

        String imageKey = actor.getImageKey();

        if (imageKey == null || imageKey.isBlank()) {
            throw new EntityNotFoundException(
                    "L'attore non ha un'immagine associata"
            );
        }

        return mediaService.downloadActorImage(imageKey);
    }

    public Actor getActorById(Long actorId) {
        return actorRepository.findById(actorId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Attore non trovato: " + actorId
                ));
    }

    private void registerMediaReplacement(
            String oldKey,
            String newKey,
            Consumer<String> deleteMedia,
            String mediaType
    ) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        if (oldKey == null || oldKey.isBlank()) {
                            return;
                        }

                        try {
                            deleteMedia.accept(oldKey);

                        } catch (RuntimeException e) {
                            log.error(
                                    "Errore durante l'eliminazione del vecchio {}: {}",
                                    mediaType,
                                    oldKey,
                                    e
                            );
                        }
                    }

                    @Override
                    public void afterCompletion(int status) {

                        if (status == TransactionSynchronization.STATUS_COMMITTED) {
                            return;
                        }

                        if (status == TransactionSynchronization.STATUS_UNKNOWN) {
                            log.error(
                                    "Stato della transazione sconosciuto: impossibile stabilire "
                                            + "se eliminare il nuovo {}: {}",
                                    mediaType,
                                    newKey
                            );
                            return;
                        }

                        if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                            try {
                                deleteMedia.accept(newKey);

                            } catch (RuntimeException e) {
                                log.error(
                                        "Errore durante l'eliminazione del nuovo {} dopo rollback: {}",
                                        mediaType,
                                        newKey,
                                        e
                                );
                            }
                        }
                    }
                }
        );
    }
}