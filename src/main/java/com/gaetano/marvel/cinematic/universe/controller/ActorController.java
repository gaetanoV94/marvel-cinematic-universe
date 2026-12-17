package com.gaetano.marvel.cinematic.universe.controller;

import java.io.IOException;
import java.util.List;

import com.gaetano.marvel.cinematic.universe.entity.Actor;
import com.gaetano.marvel.cinematic.universe.record.response.ActorImageUploadGrantResponse;
import com.gaetano.marvel.cinematic.universe.service.ActorImageUploadGrantService;
import com.gaetano.marvel.cinematic.universe.service.ActorService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

@RestController
@RequestMapping("/api/actors")
public class ActorController {

    private final ActorService actorService;
    private final ActorImageUploadGrantService actorImageUploadGrantService;

    public ActorController(ActorService actorService, ActorImageUploadGrantService actorImageUploadGrantService) {
        this.actorService = actorService;
        this.actorImageUploadGrantService = actorImageUploadGrantService;
    }

    @GetMapping("/filter")
    public ResponseEntity<List<Actor>> filter(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String surname
    ) {
        return ResponseEntity.ok(
                actorService.filterActors(name, surname)
        );
    }

    @PostMapping(
            value = "/{actorId}/image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Void> uploadActorImage(
            @PathVariable Long actorId,
            @RequestHeader("X-Actor-Image-Token") String token,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        actorImageUploadGrantService.uploadActorImage(actorId, token, file);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{actorId}/image/grant")
    public ResponseEntity<ActorImageUploadGrantResponse> createActorImageGrant(
            @PathVariable Long actorId
    ) {
        Actor actor = actorService.getActorById(actorId);

        return ResponseEntity.ok(
                actorImageUploadGrantService.createGrant(actor)
        );
    }

    @PostMapping("/{actorId}/image/renew")
    public ResponseEntity<ActorImageUploadGrantResponse> renewActorImageGrant(
            @PathVariable Long actorId,
            @RequestHeader("X-Actor-Image-Token") String token
    ) {
        return ResponseEntity.ok(
                actorImageUploadGrantService.renewGrant(actorId, token)
        );
    }

    @GetMapping("/{actorId}/image")
    public ResponseEntity<byte[]> downloadActorImage(
            @PathVariable Long actorId
    ) {

        ResponseBytes<GetObjectResponse> image =
                actorService.downloadActorImage(actorId);

        String contentType = image.response().contentType();

        MediaType mediaType = contentType != null
                ? MediaType.parseMediaType(contentType)
                : MediaType.APPLICATION_OCTET_STREAM;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(image.asByteArray());
    }
}