package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SchemaInitializerTest {
    @Test
    void initializeCreatesTablesAndIsIdempotent() {
        JdbcTemplate jdbc = TestDatabase.freshJdbcTemplate();
        SchemaInitializer initializer = new SchemaInitializer(jdbc);
        initializer.initialize();
        initializer.initialize();

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM transactions", Integer.class));
    }

    @Test
    void dataSourceConstructorInitializesSchema() {
        JdbcTemplate jdbc = TestDatabase.freshJdbcTemplate();
        new SchemaInitializer(jdbc.getDataSource()).initialize();

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
    }

    @Test
    void transactionsRequireExistingUser() {
        JdbcTemplate jdbc = TestDatabase.freshJdbcTemplate();
        new SchemaInitializer(jdbc).initialize();

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "INSERT INTO transactions (user_id, description, amount, type, proof_path, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                999, "Tanpa pengguna", 1000L, "INCOME", null,
                Timestamp.valueOf(LocalDateTime.now())));
    }
}
