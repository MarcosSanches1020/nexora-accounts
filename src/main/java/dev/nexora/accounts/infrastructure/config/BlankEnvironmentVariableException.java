package dev.nexora.accounts.infrastructure.config;

import java.util.List;

/** Vazia o Spring da como resolvida; o driver do Postgres cai no usuario do SO e o erro aponta o lugar errado. */
public class BlankEnvironmentVariableException extends IllegalStateException {

    private final List<String> blankVariables;

    public BlankEnvironmentVariableException(List<String> blankVariables) {
        super(blankVariables.toString());
        this.blankVariables = List.copyOf(blankVariables);
    }

    public List<String> getBlankVariables() {
        return blankVariables;
    }
}
