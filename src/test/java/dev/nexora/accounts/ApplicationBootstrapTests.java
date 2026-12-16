package dev.nexora.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApplicationBootstrapTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void connectsToPostgres() {
        String product = jdbc.queryForObject("SELECT version()", String.class);

        assertThat(product).startsWith("PostgreSQL 18");
    }

    @Test
    void flywayCreatesItsSchemaHistoryTable() {
        Boolean exists = jdbc.queryForObject(
                "SELECT to_regclass('flyway_schema_history') IS NOT NULL", Boolean.class);

        assertThat(exists).isTrue();
    }
}
