package com.slotrelay.exception;

/** Becomes HTTP 409: the request is valid, but the current state does not allow it. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
