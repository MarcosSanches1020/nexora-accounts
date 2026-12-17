package dev.nexora.accounts.domain.exception;

public class InvalidAccountNumberException extends RuntimeException {

    public InvalidAccountNumberException(String message) {
        super(message);
    }
}
