package dev.nexora.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.env.MissingRequiredPropertiesException;
import org.springframework.mock.env.MockEnvironment;

import dev.nexora.accounts.infrastructure.config.BlankEnvironmentVariableException;

/** As duas excecoes saem antes de qualquer bean existir: o tipo delas prova que o Postgres nao foi tocado. */
@ExtendWith(OutputCaptureExtension.class)
class RequiredEnvironmentVariableBootTests {

    /** Sem isto o Boot carregaria tambem o config/application.properties de teste, que preenche as variaveis. */
    private static final String PRODUCTION_CONFIG_ONLY = "classpath:/application.properties";

    private static final String ANY_VALUE = "valor-qualquer";

    private static final List<String> REQUIRED_VARIABLES = List.of(
            "ACCOUNTS_DB_USER",
            "ACCOUNTS_DB_PASSWORD");

    private static final List<String> BLANK_VALUES = List.of("", "   ", "\t");

    @ParameterizedTest
    @FieldSource("REQUIRED_VARIABLES")
    void refusesToStartWhenARequiredVariableIsMissing(String missing, CapturedOutput output) {
        MockEnvironment environment = productionEnvironmentWithAllRequiredExcept(missing);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(MissingRequiredPropertiesException.class);

        assertThat(output)
                .contains("Variavel de ambiente obrigatoria nao definida: " + missing)
                .contains("defina " + missing + " no .env.local");
    }

    @ParameterizedTest
    @MethodSource("everyRequiredVariableWithEveryBlankValue")
    void refusesToStartWhenARequiredVariableIsBlank(String variable, String blank, CapturedOutput output) {
        MockEnvironment environment = productionEnvironmentWithAllRequiredExcept(variable)
                .withProperty(variable, blank);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(BlankEnvironmentVariableException.class);

        assertThat(output)
                .contains("Variavel de ambiente obrigatoria vazia: " + variable)
                .contains("preencha " + variable + " no .env.local");
    }

    static Stream<Arguments> everyRequiredVariableWithEveryBlankValue() {
        return REQUIRED_VARIABLES.stream()
                .flatMap(variable -> BLANK_VALUES.stream().map(blank -> Arguments.of(variable, blank)));
    }

    private static MockEnvironment productionEnvironmentWithAllRequiredExcept(String excluded) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.config.location", PRODUCTION_CONFIG_ONLY);
        REQUIRED_VARIABLES.stream()
                .filter(variable -> !variable.equals(excluded))
                .forEach(variable -> environment.setProperty(variable, ANY_VALUE));
        return environment;
    }

    private static void start(MockEnvironment environment) {
        new SpringApplicationBuilder(AccountsApplication.class)
                .web(WebApplicationType.NONE)
                .environment(environment)
                .run();
    }
}
