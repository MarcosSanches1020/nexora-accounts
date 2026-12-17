package dev.nexora.accounts.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import dev.nexora.accounts.TestcontainersConfiguration;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class AccountSchemaTests {

    private static final String CHECK_VIOLATION = "23514";
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String NOT_NULL_VIOLATION = "23502";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrationV1IsRecordedInFlywaySchemaHistory() {
        Boolean success = jdbc.queryForObject(
                "SELECT success FROM flyway_schema_history WHERE version = '1'", Boolean.class);

        assertThat(success).isTrue();
    }

    @Test
    void accountNumberSequenceExistsAndDoesNotCycle() {
        Map<String, Object> sequence = jdbc.queryForMap(
                "SELECT max_value, cycle FROM pg_sequences WHERE sequencename = 'account_number_seq'");

        assertThat(sequence)
                .containsEntry("max_value", 9_999_999L)
                .containsEntry("cycle", false);
    }

    @Test
    void accountTableHasDeclaredColumnsAndTypes() {
        List<String> columns = jdbc.queryForList("""
                SELECT column_name::text || ' ' || data_type::text
                       || coalesce('(' || character_maximum_length::text || ')', '')
                       || CASE WHEN is_nullable = 'NO' THEN ' NOT NULL' ELSE '' END
                FROM information_schema.columns
                WHERE table_schema = current_schema() AND table_name = 'account'
                """, String.class);

        assertThat(columns).containsExactlyInAnyOrder(
                "id uuid NOT NULL",
                "account_type character varying(20) NOT NULL",
                "customer_id uuid",
                "owner_subject character varying(255)",
                "branch_code character(4)",
                "account_number character varying(10)",
                "system_code character varying(40)",
                "status character varying(20) NOT NULL",
                "currency character(3) NOT NULL",
                "created_at timestamp with time zone NOT NULL");
    }

    @Test
    void idIsThePrimaryKey() {
        List<String> primaryKey = jdbc.queryForList("""
                SELECT a.attname::text
                FROM pg_constraint c
                JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = ANY (c.conkey)
                WHERE c.conrelid = 'account'::regclass AND c.contype = 'p'
                """, String.class);

        assertThat(primaryKey).containsExactly("id");
    }

    @Test
    void checkingWithAllOwnerFieldsAndNoSystemCodeIsAccepted() {
        int inserted = insert(checking());

        assertThat(inserted).isEqualTo(1);
    }

    @Test
    void systemWithSystemCodeAndNoOwnerFieldsIsAccepted() {
        int inserted = insert(system());

        assertThat(inserted).isEqualTo(1);
    }

    @Test
    void checkingWithSystemCodeIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.put("system_code", "SYS_TESTE");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void systemWithCustomerIdIsRejectedByCheck() {
        Map<String, Object> account = system();
        account.put("customer_id", UUID.randomUUID());

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void systemWithOwnerSubjectIsRejectedByCheck() {
        Map<String, Object> account = system();
        account.put("owner_subject", "subject-1");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void checkingWithoutCustomerIdIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.remove("customer_id");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void checkingWithoutOwnerSubjectIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.remove("owner_subject");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void checkingWithoutBranchCodeIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.remove("branch_code");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void checkingWithoutAccountNumberIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.remove("account_number");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void systemWithAccountNumberIsRejectedByCheck() {
        Map<String, Object> account = system();
        account.put("account_number", "1234567-9");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void systemWithBranchCodeIsRejectedByCheck() {
        Map<String, Object> account = system();
        account.put("branch_code", "0001");

        assertRejected(account, CHECK_VIOLATION, "account_type_shape");
    }

    @Test
    void savingsAccountTypeIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.put("account_type", "SAVINGS");

        // SAVINGS viola account_type_valid e account_type_shape; qualquer um dos dois nomes serve
        assertRejected(account, CHECK_VIOLATION, "account_type");
    }

    @Test
    void duplicateSystemCodeIsRejectedByUnique() {
        insert(system());

        assertRejected(system(), UNIQUE_VIOLATION, "account_system_code_key");
    }

    @Test
    void customerIdHasNoForeignKey() {
        Integer foreignKeys = jdbc.queryForObject(
                "SELECT count(*) FROM pg_constraint WHERE conrelid = 'account'::regclass AND contype = 'f'",
                Integer.class);

        assertThat(foreignKeys).isZero();
    }

    @Test
    void secondCheckingForSameCustomerIsRejectedByUnique() {
        Map<String, Object> first = checking();
        insert(first);
        Map<String, Object> second = checking();
        second.put("customer_id", first.get("customer_id"));
        second.put("account_number", "0000023-0");

        assertRejected(second, UNIQUE_VIOLATION, "account_checking_customer_uq");
    }

    @Test
    void secondCheckingForSameOwnerSubjectIsRejectedByUnique() {
        Map<String, Object> first = checking();
        insert(first);
        Map<String, Object> second = checking();
        second.put("owner_subject", first.get("owner_subject"));
        second.put("account_number", "0000023-0");

        assertRejected(second, UNIQUE_VIOLATION, "account_checking_owner_uq");
    }

    @Test
    void duplicateBranchAndAccountNumberIsRejectedByUnique() {
        insert(checking());

        assertRejected(checking(), UNIQUE_VIOLATION, "account_branch_number_uq");
    }

    @Test
    void accountWithoutStatusIsBornActive() {
        Map<String, Object> account = checking();

        insert(account);

        String status = jdbc.queryForObject(
                "SELECT status FROM account WHERE id = ?", String.class, account.get("id"));
        assertThat(status).isEqualTo("ACTIVE");
    }

    @Test
    void frozenStatusIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.put("status", "FROZEN");

        assertRejected(account, CHECK_VIOLATION, "account_status_valid");
    }

    @Test
    void brlCurrencyIsAccepted() {
        Map<String, Object> account = checking();
        account.put("currency", "BRL");

        int inserted = insert(account);

        assertThat(inserted).isEqualTo(1);
    }

    @Test
    void usdCurrencyIsRejectedByCheck() {
        Map<String, Object> account = checking();
        account.put("currency", "USD");

        assertRejected(account, CHECK_VIOLATION, "account_currency_brl");
    }

    @Test
    void missingCurrencyIsRejectedByNotNull() {
        Map<String, Object> account = checking();
        account.remove("currency");

        assertRejected(account, NOT_NULL_VIOLATION, "currency");
    }

    private static Map<String, Object> checking() {
        Map<String, Object> account = new LinkedHashMap<>();
        account.put("id", UUID.randomUUID());
        account.put("account_type", "CHECKING");
        account.put("customer_id", UUID.randomUUID());
        account.put("owner_subject", UUID.randomUUID().toString());
        account.put("branch_code", "0001");
        account.put("account_number", "1234567-9");
        account.put("currency", "BRL");
        account.put("created_at", OffsetDateTime.now());
        return account;
    }

    private static Map<String, Object> system() {
        Map<String, Object> account = new LinkedHashMap<>();
        account.put("id", UUID.randomUUID());
        account.put("account_type", "SYSTEM");
        account.put("system_code", "SYS_TESTE");
        account.put("currency", "BRL");
        account.put("created_at", OffsetDateTime.now());
        return account;
    }

    private int insert(Map<String, Object> account) {
        String columns = String.join(", ", account.keySet());
        String placeholders = String.join(", ", Collections.nCopies(account.size(), "?"));
        return jdbc.update(
                "INSERT INTO account (" + columns + ") VALUES (" + placeholders + ")",
                account.values().toArray());
    }

    private void assertRejected(Map<String, Object> account, String sqlState, String violated) {
        Throwable thrown = catchThrowable(() -> insert(account));

        assertThat(thrown).isInstanceOf(DataIntegrityViolationException.class);
        SQLException cause = (SQLException) ((DataIntegrityViolationException) thrown).getMostSpecificCause();
        assertThat(cause.getSQLState()).isEqualTo(sqlState);
        assertThat(cause.getMessage()).contains(violated);
    }
}
