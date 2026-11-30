package org.delcom.ifs25022springbootcashflow.usecase;

import org.delcom.ifs25022springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25022springbootcashflow.adapter.repository.InMemoryTransactionRepository;
import org.delcom.ifs25022springbootcashflow.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25022springbootcashflow.domain.entity.*;
import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UseCaseTest {
    private InMemoryUserRepository users;
    private InMemoryTransactionRepository transactions;
    private AuthUseCase auth;
    private FinanceUseCase finance;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        transactions = new InMemoryTransactionRepository();
        auth = new AuthUseCase(users);
        finance = new FinanceUseCase(transactions);
    }

    @Test
    void authRegisterLoginAndRootAdmin() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        assertEquals(1, user.getId());
        assertSame(user, auth.login("budi", "rahasia"));
        assertThrows(DomainException.class,
                () -> auth.register("budi", "baru", "Budi"));
        assertThrows(DomainException.class,
                () -> auth.login("budi", "salah"));
        assertThrows(DomainException.class,
                () -> auth.login("", "rahasia"));
        assertThrows(DomainException.class,
                () -> auth.login("tidak-ada", "rahasia"));
        assertThrows(DomainException.class,
                () -> auth.login("  ", "rahasia"));
        assertThrows(DomainException.class,
                () -> auth.login(null, null));
        assertThrows(DomainException.class,
                () -> auth.login("budi", null));
        assertThrows(DomainException.class,
                () -> auth.login("budi", " "));
        assertThrows(DomainException.class,
                () -> auth.login("tidak-ada", "rahasia"));
        assertThrows(DomainException.class,
                () -> auth.register("", "rahasia", "Budi"));
        assertThrows(DomainException.class,
                () -> auth.register("user", "", "Budi"));
        assertThrows(DomainException.class,
                () -> auth.register("user", "rahasia", ""));
        assertThrows(DomainException.class,
                () -> auth.register("user", null, "Budi"));
        assertThrows(DomainException.class,
                () -> auth.register("user", "   ", "Budi"));
        assertThrows(DomainException.class,
                () -> auth.register("user", "rahasia", null));
        assertThrows(DomainException.class,
                () -> auth.register(null, null, null));

        User root = auth.ensureRootAdmin("root", "admin");
        assertEquals(Role.ADMIN, root.getRole());
        assertSame(root, auth.ensureRootAdmin("root", "lain"));
        auth.ensureRootAdmin("", "");
        auth.ensureRootAdmin(null, null);
        assertEquals(Role.ADMIN, auth.ensureRootAdmin("root", "admin").getRole());
        User nonAdmin = auth.register("operator", "lama", "Operator");
        nonAdmin.setRole(Role.USER);
        users.save(nonAdmin);
        assertEquals(Role.ADMIN, auth.ensureRootAdmin("operator", "baru").getRole());
    }

    @Test
    void financeCrudFilterBalanceAndOwnership() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        Transaction income = finance.create(user.getId(), "Gaji", 500000,
                TransactionType.INCOME, null);
        Transaction expense = finance.create(user.getId(), "Makan", 25000,
                TransactionType.EXPENSE, "bukti.png");
        assertEquals(475000, finance.getBalance(user.getId()));
        assertEquals(2, finance.listTransactions(user.getId()).size());
        assertEquals(1, finance.listTransactions(user.getId(), "gaji", null,
                SortOption.NEWEST_FIRST).size());
        assertEquals(1, finance.listTransactions(user.getId(), "", TransactionTypeFilter.EXPENSE,
                SortOption.OLDEST_FIRST).size());
        assertEquals(1, finance.listTransactions(user.getId(), "", TransactionTypeFilter.INCOME,
                null).size());
        assertEquals(2, finance.listTransactions(user.getId(), "", TransactionTypeFilter.ALL,
                SortOption.NEWEST_FIRST).size());
        assertEquals(2, finance.listTransactions(user.getId(), "", null,
                SortOption.AMOUNT_HIGHEST).size());

        Transaction updated = finance.update(user.getId(), income.getId(),
                "Gaji baru", 600000, TransactionType.INCOME, null);
        assertEquals("Gaji baru", updated.getDescription());
        assertEquals(updated, finance.get(user.getId(), updated.getId()));
        finance.delete(user.getId(), expense.getId());
        assertThrows(DomainException.class,
                () -> finance.get(user.getId(), 999));

        assertThrows(DomainException.class,
                () -> finance.create(user.getId(), " ", 100, TransactionType.INCOME, null));
        assertThrows(DomainException.class,
                () -> finance.create(user.getId(), "X", 0, TransactionType.INCOME, null));
        assertThrows(DomainException.class,
                () -> finance.create(user.getId(), "X", 100, null, null));
        assertThrows(DomainException.class,
                () -> finance.update(999, income.getId(), "X", 100,
                        TransactionType.INCOME, null));
        assertThrows(DomainException.class,
                () -> finance.delete(999, income.getId()));
        assertThrows(DomainException.class,
                () -> finance.update(user.getId(), 999, "X", 100,
                        TransactionType.INCOME, null));
        assertThrows(DomainException.class,
                () -> finance.delete(user.getId(), 999));
        assertThrows(DomainException.class,
                () -> finance.get(999, income.getId()));
        assertThrows(DomainException.class,
                () -> finance.update(user.getId(), income.getId(), null, 100,
                        TransactionType.INCOME, null));
        assertThrows(DomainException.class,
                () -> finance.update(user.getId(), income.getId(), "X", -1,
                        TransactionType.INCOME, null));
        assertEquals(1, finance.listTransactions(user.getId(), null, null, null).size());
    }

    @Test
    void userUseCaseAndAiUseCaseWork() throws Exception {
        User user = auth.register("budi", "lama", "Budi");
        UserUseCase userUseCase = new UserUseCase(users);
        assertEquals(1, userUseCase.listUsers().size());
        assertEquals("Budi Baru", userUseCase.updateProfile(user.getId(),
                "Budi Baru", "foto.png").getFullName());
        assertTrue(userUseCase.changePassword(user.getId(), "lama", "baru")
                .getPasswordHash().length() == 64);
        assertThrows(DomainException.class,
                () -> userUseCase.changePassword(user.getId(), "salah", "baru"));
        assertThrows(DomainException.class,
                () -> userUseCase.updateProfile(user.getId(), " ", null));
        assertThrows(DomainException.class,
                () -> userUseCase.updateProfile(user.getId(), null, null));
        assertThrows(DomainException.class,
                () -> userUseCase.changePassword(user.getId(), "baru", ""));
        assertThrows(DomainException.class,
                () -> userUseCase.changePassword(user.getId(), "baru", ""));
        assertThrows(DomainException.class,
                () -> userUseCase.changePassword(user.getId(), null, "baru"));
        assertThrows(DomainException.class,
                () -> userUseCase.changePassword(user.getId(), "baru", null));
        assertThrows(DomainException.class,
                () -> userUseCase.getUser(999));

        FinanceAiUseCase ai = new FinanceAiUseCase(new InMemoryFinanceAiService(), transactions);
        assertEquals(1, ai.generateTransactions("Belanja Rp 10.000").size());
        var salary = ai.generateTransactions("gaji 5 juta").get(0);
        assertEquals("gaji", salary.getDescription());
        assertEquals(5_000_000, salary.getAmount());
        assertEquals(TransactionType.INCOME, salary.getType());
        assertEquals(5_000_000, ai.generateTransactions("gaji lima juta").get(0).getAmount());
        var meal = ai.generateTransactions("Makan siang dua puluh lima ribu").get(0);
        assertEquals("Makan siang", meal.getDescription());
        assertEquals(25_000, meal.getAmount());
        assertEquals(TransactionType.EXPENSE, meal.getType());
        assertEquals(5_500_000, ai.generateTransactions("Gaji 5 juta 500 ribu").get(0).getAmount());
        assertEquals(250_000, ai.generateTransactions("Transfer dua ratus lima puluh ribu").get(0).getAmount());
        assertTrue(ai.generateTransactions(" ").isEmpty());
        assertThrows(DomainException.class, () -> userUseCase.deleteUser(999));
        userUseCase.deleteUser(user.getId());
    }

    @Test
    void invalidIdsAreRejectedBeforeAnyLookup() {
        UserUseCase userUseCase = new UserUseCase(users);
        FinanceAiUseCase ai = new FinanceAiUseCase(new InMemoryFinanceAiService(), transactions);
        List<AiGeneratedTransaction> drafts = List.of(
                new AiGeneratedTransaction("Kopi", 10_000, TransactionType.EXPENSE));
        for (Integer bad : new Integer[]{null, 0, -5}) {
            assertInvalidId(() -> finance.create(bad, "X", 100, TransactionType.INCOME, null));
            assertInvalidId(() -> finance.update(bad, 1, "X", 100, TransactionType.INCOME, null));
            assertInvalidId(() -> finance.update(1, bad, "X", 100, TransactionType.INCOME, null));
            assertInvalidId(() -> finance.delete(bad, 1));
            assertInvalidId(() -> finance.delete(1, bad));
            assertInvalidId(() -> finance.get(bad, 1));
            assertInvalidId(() -> finance.get(1, bad));
            assertInvalidId(() -> finance.getBalance(bad));
            assertInvalidId(() -> finance.listTransactions(bad));
            assertInvalidId(() -> finance.listTransactions(bad, "", TransactionTypeFilter.ALL,
                    SortOption.NEWEST_FIRST));
            assertInvalidId(() -> userUseCase.getUser(bad));
            assertInvalidId(() -> userUseCase.updateProfile(bad, "Budi", null));
            assertInvalidId(() -> userUseCase.changePassword(bad, "lama", "baru"));
            assertInvalidId(() -> userUseCase.deleteUser(bad));
            assertInvalidId(() -> ai.saveGeneratedTransactions(bad, drafts));
        }
    }

    @Test
    void aiUseCaseGeneratesAndSavesValidatedDrafts() throws Exception {
        User user = auth.register("budi", "rahasia", "Budi");
        FinanceAiUseCase ai = new FinanceAiUseCase(new InMemoryFinanceAiService(), transactions);
        assertEquals(1, ai.generateTransactions("Gaji 5 juta").size());

        List<AiGeneratedTransaction> drafts = List.of(
                new AiGeneratedTransaction("  Gaji  ", 5_000_000, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan", 25_000, TransactionType.EXPENSE));
        List<Transaction> saved = ai.saveGeneratedTransactions(user.getId(), drafts);
        assertEquals(2, saved.size());
        assertEquals("Gaji", saved.get(0).getDescription());
        assertNull(saved.get(0).getProofPath());
        assertEquals(4_975_000, finance.getBalance(user.getId()));

        AiGeneratedTransaction valid = new AiGeneratedTransaction("Kopi", 10_000,
                TransactionType.EXPENSE);
        for (AiGeneratedTransaction bad : Arrays.asList(null,
                new AiGeneratedTransaction(null, 100, TransactionType.INCOME),
                new AiGeneratedTransaction(" ", 100, TransactionType.INCOME),
                new AiGeneratedTransaction("X", 0, TransactionType.INCOME),
                new AiGeneratedTransaction("X", -1, TransactionType.INCOME),
                new AiGeneratedTransaction("X", 100, null))) {
            List<AiGeneratedTransaction> batch = Arrays.asList(valid, bad);
            assertThrows(ValidationException.class,
                    () -> ai.saveGeneratedTransactions(user.getId(), batch));
        }
        assertThrows(ValidationException.class,
                () -> ai.saveGeneratedTransactions(user.getId(), null));
        assertThrows(ValidationException.class,
                () -> ai.saveGeneratedTransactions(user.getId(), List.of()));
        assertEquals(2, finance.listTransactions(user.getId()).size());
    }

    private void assertInvalidId(Executable executable) {
        ValidationException exception = assertThrows(ValidationException.class, executable);
        assertEquals("ID tidak valid", exception.getMessage());
    }
}
