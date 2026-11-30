package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Role;
import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcTransactionRepositoryTest {
    private JdbcTemplate jdbc;
    private JdbcTransactionRepository transactions;
    private User budi;
    private User admin;

    @BeforeEach
    void setUp() {
        jdbc = TestDatabase.freshJdbcTemplate();
        new SchemaInitializer(jdbc).initialize();
        JdbcUserRepository users = new JdbcUserRepository(jdbc);
        transactions = new JdbcTransactionRepository(jdbc);
        budi = users.save(new User(null, "budi", "hash", "Budi", Role.USER, null));
        admin = users.save(new User(null, "root", "hash", "Admin", Role.ADMIN, null));
    }

    @Test
    void dataSourceConstructorWorks() {
        JdbcTransactionRepository repository = new JdbcTransactionRepository(jdbc.getDataSource());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void saveReadUpdateAndDeleteTransactions() {
        Transaction income = transactions.save(new Transaction(null, budi.getId(), "Gaji", 5_000_000,
                TransactionType.INCOME, null, LocalDateTime.of(2026, 11, 28, 8, 0)));
        Transaction expense = transactions.save(new Transaction(null, budi.getId(), "Kopi", 25_000,
                TransactionType.EXPENSE, "kopi.png", LocalDateTime.of(2026, 11, 29, 8, 0)));

        assertNotNull(income.getId());
        assertEquals("Gaji", transactions.findById(income.getId()).orElseThrow().getDescription());
        assertEquals("kopi.png", transactions.findById(expense.getId()).orElseThrow().getProofPath());
        assertTrue(transactions.findById(-1).isEmpty());
        assertEquals(List.of(expense.getId(), income.getId()),
                transactions.findAll().stream().map(Transaction::getId).toList());

        income.setDescription("Gaji bulanan");
        income.setAmount(6_000_000);
        income.setProofPath("gaji.png");
        transactions.save(income);
        Transaction updated = transactions.findById(income.getId()).orElseThrow();
        assertEquals("Gaji bulanan", updated.getDescription());
        assertEquals(6_000_000, updated.getAmount());
        assertEquals("gaji.png", updated.getProofPath());

        transactions.deleteById(expense.getId());
        transactions.deleteById(-1);
        assertTrue(transactions.findById(expense.getId()).isEmpty());
    }

    @Test
    void findAndSearchFilterByUserTypeAndKeyword() {
        Transaction income = transactions.save(new Transaction(null, budi.getId(), "Gaji", 5_000_000,
                TransactionType.INCOME, null, LocalDateTime.of(2026, 11, 28, 8, 0)));
        Transaction expense = transactions.save(new Transaction(null, budi.getId(), "Kopi", 25_000,
                TransactionType.EXPENSE, null, LocalDateTime.of(2026, 11, 29, 8, 0)));
        transactions.save(new Transaction(null, admin.getId(), "Biaya admin", 1_000,
                TransactionType.EXPENSE, null, LocalDateTime.of(2026, 11, 30, 8, 0)));

        assertEquals(3, transactions.findAll().size());
        assertEquals(List.of(expense.getId(), income.getId()),
                ids(transactions.findByUserId(budi.getId())));
        assertEquals(List.of(income.getId()),
                ids(transactions.findByUserIdAndType(budi.getId(), TransactionType.INCOME)));
        assertEquals(List.of(income.getId()), ids(transactions.search(budi.getId(), "gAjI", null)));
        assertEquals(List.of(expense.getId()),
                ids(transactions.search(budi.getId(), null, TransactionType.EXPENSE)));
        assertEquals(List.of(expense.getId()),
                ids(transactions.search(budi.getId(), "", TransactionType.EXPENSE)));
        assertEquals(List.of(expense.getId(), income.getId()),
                ids(transactions.search(budi.getId(), null, null)));
        assertTrue(transactions.search(budi.getId(), "tidak-ada", null).isEmpty());
    }

    @Test
    void mapperAllowsLegacyNullTimestamp() {
        jdbc.execute("ALTER TABLE transactions ALTER COLUMN created_at DROP NOT NULL");
        jdbc.update("INSERT INTO transactions (user_id, description, amount, type, proof_path, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                new Object[]{budi.getId(), "Legacy", 1000L, "INCOME", null, null});
        Integer id = jdbc.queryForObject(
                "SELECT id FROM transactions WHERE description = ?", Integer.class, "Legacy");

        Transaction legacy = transactions.findById(id).orElseThrow();

        assertNull(legacy.getCreatedAt());
    }

    private List<Integer> ids(List<Transaction> values) {
        return values.stream().map(Transaction::getId).toList();
    }
}
