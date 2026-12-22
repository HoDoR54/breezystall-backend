package com.breezystall.common.infrastructure.storage;

/**
 * Infrastructure failure talking to object storage. Deliberately not a
 * {@code BaseException} — storage outages are server errors (500), not client
 * errors.
 */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
