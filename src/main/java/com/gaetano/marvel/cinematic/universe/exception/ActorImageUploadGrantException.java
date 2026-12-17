package com.gaetano.marvel.cinematic.universe.exception;

import org.springframework.http.HttpStatus;

public class ActorImageUploadGrantException extends RuntimeException {

    private final HttpStatus status;

    public ActorImageUploadGrantException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
