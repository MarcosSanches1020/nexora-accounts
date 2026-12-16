package dev.nexora.accounts.infrastructure.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

/** Placeholder sem default nao quebra o boot: o erro so apareceria no Postgres, com o texto literal como usuario. */
public class RequiredEnvironmentVariables
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String[] REQUIRED_VARIABLES = {
            "ACCOUNTS_DB_USER",
            "ACCOUNTS_DB_PASSWORD",
    };

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment environment = context.getEnvironment();
        rejectBlank(environment);
        environment.setRequiredProperties(REQUIRED_VARIABLES);
    }

    private static void rejectBlank(ConfigurableEnvironment environment) {
        List<String> blank = Arrays.stream(REQUIRED_VARIABLES)
                .filter(name -> isDefinedButBlank(environment.getProperty(name)))
                .toList();
        if (!blank.isEmpty()) {
            throw new BlankEnvironmentVariableException(blank);
        }
    }

    private static boolean isDefinedButBlank(String value) {
        return value != null && value.isBlank();
    }
}
