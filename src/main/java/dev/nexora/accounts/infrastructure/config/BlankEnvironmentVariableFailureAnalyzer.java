package dev.nexora.accounts.infrastructure.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

public class BlankEnvironmentVariableFailureAnalyzer
        extends AbstractFailureAnalyzer<BlankEnvironmentVariableException> {

    private static final String NAME_SEPARATOR = ", ";

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, BlankEnvironmentVariableException cause) {
        String blank = String.join(NAME_SEPARATOR, cause.getBlankVariables());
        return new FailureAnalysis(
                "Variavel de ambiente obrigatoria vazia: " + blank,
                "preencha " + blank + " no .env.local (a variavel existe, mas sem valor) e carregue"
                        + " o arquivo no ambiente antes de subir a aplicacao (ver .env.example).",
                cause);
    }
}
