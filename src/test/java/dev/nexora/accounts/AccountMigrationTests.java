package dev.nexora.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AccountMigrationTests {

    private static final String CHECK = "23514";
    private static final String UNIQUE = "23505";
    private static final String NOT_NULL = "23502";

    private static final String INSERT = """
            INSERT INTO account (id, account_type, customer_id, owner_subject, branch_code,
                                 account_number, system_code, status, currency, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, now())""";

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanTable() {
        jdbc.update("DELETE FROM account");
    }

    @Test
    void v1IsRecordedInFlywaySchemaHistory() {
        Boolean success = jdbc.queryForObject(
                "SELECT success FROM flyway_schema_history WHERE version = '1'", Boolean.class);

        assertThat(success).isTrue();
    }

    @Test
    void accountColumnsHaveDeclaredTypesAndNullability() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT column_name, data_type, character_maximum_length, is_nullable
                FROM information_schema.columns WHERE table_name = 'account'""");

        assertThat(rows).hasSize(10);
        assertColumn(rows, "id", "uuid", null, "NO");
        assertColumn(rows, "account_type", "character varying", 20, "NO");
        assertColumn(rows, "customer_id", "uuid", null, "YES");
        assertColumn(rows, "owner_subject", "character varying", 255, "YES");
        assertColumn(rows, "branch_code", "character", 4, "YES");
        assertColumn(rows, "account_number", "character varying", 10, "YES");
        assertColumn(rows, "system_code", "character varying", 40, "YES");
        assertColumn(rows, "status", "character varying", 20, "NO");
        assertColumn(rows, "currency", "character", 3, "NO");
        assertColumn(rows, "created_at", "timestamp with time zone", null, "NO");
    }

    @Test
    void accountNumberSequenceStopsAtSevenDigitsWithoutCycling() {
        Map<String, Object> sequence = jdbc.queryForMap(
                "SELECT max_value, cycle FROM pg_sequences WHERE sequencename = 'account_number_seq'");

        assertThat(((Number) sequence.get("max_value")).longValue()).isEqualTo(9999999L);
        assertThat(sequence.get("cycle")).isEqualTo(false);
    }

    @Test
    void customerIdHasNoForeignKey() {
        Integer foreignKeys = jdbc.queryForObject("""
                SELECT count(*) FROM pg_constraint
                WHERE conrelid = 'account'::regclass AND contype = 'f'""", Integer.class);

        assertThat(foreignKeys).isZero();
    }

    @Test
    void validCheckingIsAccepted() {
        assertThatCode(() -> checking("c1", "o1", "0001", "1234567-9")).doesNotThrowAnyException();
    }

    @Test
    void checkingWithSystemCodeIsRejected() {
        assertRejected(() -> insert("CHECKING", UUID.randomUUID(), "o1", "0001", "1234567-9",
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void checkingWithoutCustomerIdIsRejected() {
        assertRejected(() -> insert("CHECKING", null, "o1", "0001", "1234567-9",
                null, "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void checkingWithoutOwnerSubjectIsRejected() {
        assertRejected(() -> insert("CHECKING", UUID.randomUUID(), null, "0001", "1234567-9",
                null, "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void checkingWithoutBranchCodeIsRejected() {
        assertRejected(() -> insert("CHECKING", UUID.randomUUID(), "o1", null, "1234567-9",
                null, "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void checkingWithoutAccountNumberIsRejected() {
        assertRejected(() -> insert("CHECKING", UUID.randomUUID(), "o1", "0001", null,
                null, "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void validSystemIsAccepted() {
        assertThatCode(() -> system("SYS_PIX_LIQUIDACAO")).doesNotThrowAnyException();
    }

    @Test
    void systemWithCustomerIdIsRejected() {
        assertRejected(() -> insert("SYSTEM", UUID.randomUUID(), null, null, null,
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void systemWithOwnerSubjectIsRejected() {
        assertRejected(() -> insert("SYSTEM", null, "o1", null, null,
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void systemWithBranchCodeIsRejected() {
        assertRejected(() -> insert("SYSTEM", null, null, "0001", null,
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void systemWithAccountNumberIsRejected() {
        assertRejected(() -> insert("SYSTEM", null, null, null, "1234567-9",
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void systemWithoutSystemCodeIsRejectedByCheck() {
        assertRejected(() -> insert("SYSTEM", null, null, null, null,
                null, "ACTIVE", "BRL"), CHECK, "account_type_shape");
    }

    @Test
    void savingsAccountTypeIsRejected() {
        assertRejected(() -> insert("SAVINGS", null, null, null, null,
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "BRL"), CHECK, "account_account_type_check");
    }

    @Test
    void statusDefaultsToActive() {
        UUID id = UUID.randomUUID();

        jdbc.update("""
                INSERT INTO account (id, account_type, system_code, currency, created_at)
                VALUES (?, 'SYSTEM', 'SYS_PIX_LIQUIDACAO', 'BRL', now())""", id);

        String status = jdbc.queryForObject("SELECT status FROM account WHERE id = ?", String.class, id);
        assertThat(status).isEqualTo("ACTIVE");
    }

    @Test
    void activeStatusIsAccepted() {
        assertThatCode(() -> systemWithStatus("ACTIVE")).doesNotThrowAnyException();
    }

    @Test
    void blockedStatusIsAccepted() {
        assertThatCode(() -> systemWithStatus("BLOCKED")).doesNotThrowAnyException();
    }

    @Test
    void closedStatusIsAccepted() {
        assertThatCode(() -> systemWithStatus("CLOSED")).doesNotThrowAnyException();
    }

    @Test
    void frozenStatusIsRejected() {
        assertRejected(() -> systemWithStatus("FROZEN"), CHECK, "account_status_check");
    }

    @Test
    void brlCurrencyIsAccepted() {
        assertThatCode(() -> system("SYS_PIX_LIQUIDACAO")).doesNotThrowAnyException();
    }

    @Test
    void usdCurrencyIsRejected() {
        assertRejected(() -> insert("SYSTEM", null, null, null, null,
                "SYS_PIX_LIQUIDACAO", "ACTIVE", "USD"), CHECK, "account_currency_check");
    }

    @Test
    void missingCurrencyIsRejected() {
        assertNotNullViolation(() -> jdbc.update("""
                INSERT INTO account (id, account_type, system_code, created_at)
                VALUES (?, 'SYSTEM', 'SYS_PIX_LIQUIDACAO', now())""", UUID.randomUUID()),
                "currency");
    }

    @Test
    void duplicateSystemCodeIsRejected() {
        system("SYS_PIX_LIQUIDACAO");

        assertRejected(() -> system("SYS_PIX_LIQUIDACAO"), UNIQUE, "account_system_code_key");
    }

    @Test
    void secondCheckingForSameCustomerIsRejected() {
        UUID customer = UUID.randomUUID();
        insert("CHECKING", customer, "o1", "0001", "1234567-9", null, "ACTIVE", "BRL");

        assertRejected(() -> insert("CHECKING", customer, "o2", "0001", "7654321-8",
                null, "ACTIVE", "BRL"), UNIQUE, "account_checking_customer_uq");
    }

    @Test
    void secondCheckingForSameOwnerSubjectIsRejected() {
        insert("CHECKING", UUID.randomUUID(), "o1", "0001", "1234567-9", null, "ACTIVE", "BRL");

        assertRejected(() -> insert("CHECKING", UUID.randomUUID(), "o1", "0001", "7654321-8",
                null, "ACTIVE", "BRL"), UNIQUE, "account_checking_owner_subject_uq");
    }

    @Test
    void duplicateBranchAndAccountNumberIsRejected() {
        checking("c1", "o1", "0001", "1234567-9");

        assertRejected(() -> checking("c2", "o2", "0001", "1234567-9"),
                UNIQUE, "account_branch_account_number_key");
    }

    @Test
    void sameAccountNumberInAnotherBranchIsAccepted() {
        checking("c1", "o1", "0001", "1234567-9");

        assertThatCode(() -> checking("c2", "o2", "0002", "1234567-9")).doesNotThrowAnyException();
    }

    @Test
    void anotherAccountNumberInSameBranchIsAccepted() {
        checking("c1", "o1", "0001", "1234567-9");

        assertThatCode(() -> checking("c2", "o2", "0001", "7654321-8")).doesNotThrowAnyException();
    }

    private void checking(String customerKey, String owner, String branch, String number) {
        insert("CHECKING", UUID.nameUUIDFromBytes(customerKey.getBytes()), owner, branch, number,
                null, "ACTIVE", "BRL");
    }

    private void system(String code) {
        insert("SYSTEM", null, null, null, null, code, "ACTIVE", "BRL");
    }

    private void systemWithStatus(String status) {
        insert("SYSTEM", null, null, null, null, "SYS_PIX_LIQUIDACAO", status, "BRL");
    }

    private void insert(String type, UUID customerId, String owner, String branch, String number,
                        String systemCode, String status, String currency) {
        jdbc.update(INSERT, UUID.randomUUID(), type, customerId, owner, branch, number,
                systemCode, status, currency);
    }

    private static void assertColumn(List<Map<String, Object>> rows, String name, String type,
                                     Integer length, String nullable) {
        Map<String, Object> row = rows.stream()
                .filter(r -> name.equals(r.get("column_name"))).findFirst().orElseThrow();
        assertThat(row.get("data_type")).as(name + " type").isEqualTo(type);
        Object actualLength = row.get("character_maximum_length");
        assertThat(actualLength == null ? null : ((Number) actualLength).intValue())
                .as(name + " length").isEqualTo(length);
        assertThat(row.get("is_nullable")).as(name + " nullable").isEqualTo(nullable);
    }

    private static void assertRejected(Runnable action, String sqlState, String constraint) {
        PSQLException error = rejection(action, sqlState);
        assertThat(error.getServerErrorMessage().getConstraint()).isEqualTo(constraint);
    }

    private static void assertNotNullViolation(Runnable action, String column) {
        PSQLException error = rejection(action, NOT_NULL);
        assertThat(error.getServerErrorMessage().getColumn()).isEqualTo(column);
    }

    private static PSQLException rejection(Runnable action, String sqlState) {
        PSQLException error = null;
        try {
            action.run();
        } catch (DataAccessException e) {
            Throwable cause = e;
            while (cause != null && !(cause instanceof PSQLException)) {
                cause = cause.getCause();
            }
            error = (PSQLException) cause;
        }
        assertThat((Object) error).as("esperava violação " + sqlState).isNotNull();
        assertThat(error.getSQLState()).isEqualTo(sqlState);
        return error;
    }
}
