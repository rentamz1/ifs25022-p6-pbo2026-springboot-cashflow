package org.delcom.ifs25022springbootcashflow.domain;

import org.delcom.ifs25022springbootcashflow.domain.entity.*;
import org.delcom.ifs25022springbootcashflow.domain.exception.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.security.Provider;
import java.security.Security;

import static org.junit.jupiter.api.Assertions.*;

class DomainTest {
    @Test
    void passwordHasherIsStableAndMatches() {
        String hash = PasswordHasher.hash("rahasia");
        assertEquals(64, hash.length());
        assertTrue(PasswordHasher.matches("rahasia", hash));
        assertFalse(PasswordHasher.matches("salah", hash));
        Provider[] providers = Security.getProviders();
        for (Provider provider : providers) {
            Security.removeProvider(provider.getName());
        }
        try {
            assertThrows(IllegalStateException.class, () -> PasswordHasher.hash("rahasia"));
        } finally {
            for (Provider provider : providers) {
                Security.addProvider(provider);
            }
        }
    }

    @Test
    void entitiesSupportAllAccessorsAndAdminRole() {
        LocalDateTime now = LocalDateTime.now();
        Transaction transaction = new Transaction();
        transaction.setId(1);
        transaction.setUserId(2);
        transaction.setDescription("Gaji");
        transaction.setAmount(5000);
        transaction.setType(TransactionType.INCOME);
        transaction.setProofPath("bukti.png");
        transaction.setCreatedAt(now);
        assertEquals(1, transaction.getId());
        assertEquals(2, transaction.getUserId());
        assertEquals("Gaji", transaction.getDescription());
        assertEquals(5000, transaction.getAmount());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals("bukti.png", transaction.getProofPath());
        assertEquals(now, transaction.getCreatedAt());

        Transaction copy = new Transaction(3, 4, "Makan", 1000,
                TransactionType.EXPENSE, null, now);
        assertEquals(3, copy.getId());

        User user = new User();
        user.setId(1);
        user.setUsername("admin");
        user.setPasswordHash("hash");
        user.setFullName("Admin");
        user.setRole(Role.ADMIN);
        user.setPhotoPath("foto.png");
        assertTrue(user.isAdmin());
        assertEquals("foto.png", user.getPhotoPath());

        User ordinary = new User(2, "budi", "hash", "Budi", Role.USER, null);
        assertFalse(ordinary.isAdmin());

        AiGeneratedTransaction ai = new AiGeneratedTransaction();
        ai.setDescription("Taxi");
        ai.setAmount(25000);
        ai.setType(TransactionType.EXPENSE);
        assertEquals("Taxi", ai.getDescription());
        assertEquals(25000, ai.getAmount());
        assertEquals(TransactionType.EXPENSE, ai.getType());

        AiGeneratedTransaction aiCopy = new AiGeneratedTransaction("Gaji", 100000,
                TransactionType.INCOME);
        assertEquals("Gaji", aiCopy.getDescription());
    }

    @Test
    void sortOptionsAndEnumsExist() {
        assertTrue(SortOption.values().length >= 4);
        for (SortOption option : SortOption.values()) {
            assertNotNull(option.getLabel());
            assertNotNull(option.getComparator());
            assertEquals(option.getLabel(), option.label());
            assertNotNull(option.comparator());
        }
        assertEquals(TransactionTypeFilter.ALL, TransactionTypeFilter.ALL);
        assertEquals(2, Role.values().length);
        Transaction first = new Transaction(1, 1, "A", 100,
                TransactionType.INCOME, null, LocalDateTime.now());
        Transaction second = new Transaction(2, 1, "B", 200,
                TransactionType.EXPENSE, null, LocalDateTime.now());
        assertTrue(SortOption.NEWEST_FIRST.getComparator().compare(first, second) != 0);
        assertTrue(SortOption.OLDEST_FIRST.getComparator().compare(first, second) != 0);
        assertTrue(SortOption.AMOUNT_HIGHEST.getComparator().compare(first, second) != 0);
        assertTrue(SortOption.AMOUNT_LOWEST.getComparator().compare(first, second) != 0);
        assertTrue(SortOption.DESCRIPTION_ASC.getComparator().compare(first, second) != 0);
    }

    @Test
    void exceptionsCarryMessagesAndCauses() {
        DomainException message = new DomainException("pesan");
        DomainException caused = new DomainException("pesan", new IllegalStateException());
        assertEquals("pesan", message.getMessage());
        assertInstanceOf(IllegalStateException.class, caused.getCause());
        assertThrows(EntityNotFoundException.class, () -> {
            throw new EntityNotFoundException("tidak ada");
        });
        assertThrows(ValidationException.class, () -> {
            throw new ValidationException("tidak valid");
        });
    }
}
