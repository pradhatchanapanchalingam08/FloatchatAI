package com.floatchat.backend.exception;

/** Thrown when the Python AI microservice cannot be reached or errors out. */
public class AiServiceUnavailableException extends RuntimeException {
    public AiServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
}
