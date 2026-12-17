package dev.nexora.accounts.domain.exception;

public class InvalidAccountNumberException extends RuntimeException {

    public enum Reason { NULL, FORMAT, CHECK_DIGIT }

    private final Reason reason;

    public InvalidAccountNumberException(Reason reason) {
        super("Número de conta inválido: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
