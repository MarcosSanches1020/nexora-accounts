package dev.nexora.accounts.infrastructure.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.env.MissingRequiredPropertiesException;

public class MissingEnvironmentVariableFailureAnalyzer
        extends AbstractFailureAnalyzer<MissingRequiredPropertiesException> {

    private static final String NAME_SEPARATOR = ", ";

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, MissingRequiredPropertiesException cause) {
        String missing = String.join(NAME_SEPARATOR, cause.getMissingRequiredProperties());
        return new FailureAnalysis(
                "Variavel de ambiente obrigatoria nao definida: " + missing,
                "defina " + missing + " no .env.local e carregue o arquivo no ambiente antes de subir"
                        + " a aplicacao (ver .env.example).",
                cause);
    }
}
