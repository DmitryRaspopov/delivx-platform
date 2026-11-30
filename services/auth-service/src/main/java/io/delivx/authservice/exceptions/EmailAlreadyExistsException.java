package io.delivx.authservice.exceptions;

public class EmailAlreadyExistsException extends RuntimeException {
    private static final String DEFAULT_MESSAGE = "User with this email already exists";

    public EmailAlreadyExistsException() {
        super(DEFAULT_MESSAGE);
    }
    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}
