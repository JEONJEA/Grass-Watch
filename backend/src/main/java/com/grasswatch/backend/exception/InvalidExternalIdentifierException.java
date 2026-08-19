package com.grasswatch.backend.exception;

public class InvalidExternalIdentifierException extends RuntimeException {
    public InvalidExternalIdentifierException(String message) {
        super(message);
    }
}
