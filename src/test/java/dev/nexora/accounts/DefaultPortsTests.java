package dev.nexora.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.PropertiesPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

class DefaultPortsTests {

    private static final String PRODUCTION_CONFIG = "application.properties";

    private MockEnvironment environment;

    @BeforeEach
    void loadOnlyTheProductionConfigWithoutMachineVariables() throws IOException {
        environment = new MockEnvironment();
        new PropertiesPropertySourceLoader()
                .load(PRODUCTION_CONFIG, new ClassPathResource(PRODUCTION_CONFIG))
                .forEach(environment.getPropertySources()::addLast);
    }

    @Test
    void httpPortDefaultsTo8102() {
        assertThat(environment.getProperty("server.port")).isEqualTo("8102");
    }

    @Test
    void datasourceDefaultsToTheAccountsDatabaseOnHostPort5502() {
        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://localhost:5502/accounts");
    }
}
