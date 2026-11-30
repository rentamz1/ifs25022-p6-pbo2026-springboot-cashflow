package org.delcom.ifs25022springbootcashflow.domain.entity;

import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EntityModelTest {
    @Test
    void entityConstructorsAccessorsAndAdminRoleWork() {
        Transaction transaction = new Transaction();
        transaction.setId(7);
        transaction.setUserId(3);
        transaction.setDescription("Gaji");
        transaction.setAmount(5000000);
        transaction.setType(TransactionType.INCOME);
        transaction.setProofPath("gaji.png");
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 30, 9, 0);
        transaction.setCreatedAt(createdAt);
        assertEquals(7, transaction.getId());
        assertEquals(3, transaction.getUserId());
        assertEquals("Gaji", transaction.getDescription());
        assertEquals(5000000, transaction.getAmount());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals("gaji.png", transaction.getProofPath());
        assertEquals(createdAt, transaction.getCreatedAt());

        User user = new User();
        user.setId(3);
        user.setUsername("budi");
        user.setPasswordHash("hash");
        user.setFullName("Budi");
        user.setRole(Role.USER);
        user.setPhotoPath("budi.jpg");
        assertEquals(3, user.getId());
        assertEquals("budi", user.getUsername());
        assertEquals("hash", user.getPasswordHash());
        assertEquals("Budi", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertEquals("budi.jpg", user.getPhotoPath());
        assertFalse(user.isAdmin());
        user.setRole(Role.ADMIN);
        assertTrue(user.isAdmin());

        AiGeneratedTransaction generated = new AiGeneratedTransaction();
        generated.setDescription("Makan");
        generated.setAmount(25000);
        generated.setType(TransactionType.EXPENSE);
        assertEquals("Makan", generated.getDescription());
        assertEquals(25000, generated.getAmount());
        assertEquals(TransactionType.EXPENSE, generated.getType());
        assertArrayEquals(new Role[]{Role.ADMIN, Role.USER}, Role.values());
        assertArrayEquals(new TransactionType[]{TransactionType.INCOME, TransactionType.EXPENSE},
                TransactionType.values());
        assertArrayEquals(new TransactionTypeFilter[]{TransactionTypeFilter.ALL,
                TransactionTypeFilter.INCOME, TransactionTypeFilter.EXPENSE},
                TransactionTypeFilter.values());
    }

    @Test
    void sortOptionsExposeLabelsAndOrderTransactions() {
        LocalDateTime yesterday = LocalDateTime.of(2026, 11, 29, 8, 0);
        LocalDateTime today = yesterday.plusDays(1);
        Transaction latest = new Transaction(3, 1, "Zebra", 300,
                TransactionType.EXPENSE, null, today);
        Transaction alpha = new Transaction(2, 1, "alpha", 100,
                TransactionType.INCOME, null, yesterday);
        Transaction beta = new Transaction(1, 1, "Beta", 1000,
                TransactionType.EXPENSE, null, yesterday);
        List<Transaction> values = new ArrayList<>(List.of(alpha, latest, beta));

        assertEquals("Terbaru", SortOption.NEWEST_FIRST.getLabel());
        assertEquals("Terlama", SortOption.OLDEST_FIRST.label());
        assertEquals("Jumlah Tertinggi", SortOption.AMOUNT_HIGHEST.label());
        assertEquals("Jumlah Terendah", SortOption.AMOUNT_LOWEST.getLabel());
        assertEquals("Keterangan A-Z", SortOption.DESCRIPTION_ASC.label());
        values.sort(SortOption.NEWEST_FIRST.getComparator());
        assertEquals(List.of(latest, alpha, beta), values);
        values.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals(List.of(beta, alpha, latest), values);
        values.sort(SortOption.AMOUNT_HIGHEST.comparator());
        assertEquals(List.of(beta, latest, alpha), values);
        values.sort(SortOption.AMOUNT_LOWEST.comparator());
        assertEquals(List.of(alpha, latest, beta), values);
        values.sort(SortOption.DESCRIPTION_ASC.comparator());
        assertEquals(List.of(alpha, beta, latest), values);
    }

    @Test
    void domainExceptionsPreserveMessagesAndCause() {
        IllegalStateException cause = new IllegalStateException("cause");
        DomainException exception = new DomainException("domain", cause);
        assertEquals("domain", exception.getMessage());
        assertSame(cause, exception.getCause());
        assertEquals("not found", new EntityNotFoundException("not found").getMessage());
        assertEquals("invalid", new ValidationException("invalid").getMessage());
    }
}