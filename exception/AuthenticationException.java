package ggbackend.exception;

public class AuthenticationException extends GearGhatsException {
    public AuthenticationException() {
        super("Authentication failed.");
    }

    public AuthenticationException(String message) {
        super(message);
    }
}