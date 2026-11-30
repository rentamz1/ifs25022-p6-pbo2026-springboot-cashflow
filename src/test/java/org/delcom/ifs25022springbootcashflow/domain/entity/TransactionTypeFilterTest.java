package org.delcom.ifs25022springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTypeFilterTest {
    private final Transaction income = new Transaction(1, 1, "Gaji", 100,
            TransactionType.INCOME, null, LocalDateTime.now());
    private final Transaction expense = new Transaction(2, 1, "Makan", 50,
            TransactionType.EXPENSE, null, LocalDateTime.now());

    @Test
    void labelsAreIndonesian() {
        assertEquals("Semua", TransactionTypeFilter.ALL.label());
        assertEquals("Pemasukan", TransactionTypeFilter.INCOME.label());
        assertEquals("Pengeluaran", TransactionTypeFilter.EXPENSE.label());
    }

    @Test
    void matchesFiltersByTransactionType() {
        assertTrue(TransactionTypeFilter.ALL.matches(income));
        assertTrue(TransactionTypeFilter.ALL.matches(expense));
        assertTrue(TransactionTypeFilter.INCOME.matches(income));
        assertFalse(TransactionTypeFilter.INCOME.matches(expense));
        assertTrue(TransactionTypeFilter.EXPENSE.matches(expense));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(income));
    }

    @Test
    void nullTransactionNeverMatches() {
        for (TransactionTypeFilter filter : TransactionTypeFilter.values()) {
            assertFalse(filter.matches(null));
        }
    }
}
