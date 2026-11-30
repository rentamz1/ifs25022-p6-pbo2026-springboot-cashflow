package org.delcom.ifs25022springbootcashflow.usecase;

import org.delcom.ifs25022springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25022springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25022springbootcashflow.domain.repository.ITransactionRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FinanceUseCase {
    private final ITransactionRepository transactionRepository;

    public FinanceUseCase(ITransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Transaction create(Integer userId, String description, long amount,
                              TransactionType type, String proofPath)
            throws ValidationException {
        requireId(userId);
        validate(description, amount, type);
        return transactionRepository.save(new Transaction(null, userId, description.trim(),
                amount, type, proofPath, LocalDateTime.now()));
    }

    public Transaction update(Integer userId, Integer transactionId, String description,
                              long amount, TransactionType type, String proofPath)
            throws ValidationException, EntityNotFoundException {
        requireId(userId);
        requireId(transactionId);
        validate(description, amount, type);
        Transaction transaction = findOwned(userId, transactionId);
        transaction.setDescription(description.trim());
        transaction.setAmount(amount);
        transaction.setType(type);
        transaction.setProofPath(proofPath);
        return transactionRepository.save(transaction);
    }

    public void delete(Integer userId, Integer transactionId)
            throws ValidationException, EntityNotFoundException {
        requireId(userId);
        requireId(transactionId);
        findOwned(userId, transactionId);
        transactionRepository.deleteById(transactionId);
    }

    public Transaction get(Integer userId, Integer transactionId)
            throws ValidationException, EntityNotFoundException {
        requireId(userId);
        requireId(transactionId);
        return findOwned(userId, transactionId);
    }

    public long getBalance(Integer userId) throws ValidationException {
        requireId(userId);
        long balance = 0;
        for (Transaction transaction : transactionRepository.findByUserId(userId)) {
            balance += transaction.getType() == TransactionType.INCOME
                    ? transaction.getAmount() : -transaction.getAmount();
        }
        return balance;
    }

    public List<Transaction> listTransactions(Integer userId) throws ValidationException {
        return listTransactions(userId, "", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    public List<Transaction> listTransactions(Integer userId, String keyword,
                                               TransactionTypeFilter filter, SortOption sort)
            throws ValidationException {
        requireId(userId);
        TransactionTypeFilter typeFilter = filter == null ? TransactionTypeFilter.ALL : filter;
        List<Transaction> transactions = new ArrayList<>();
        for (Transaction transaction : transactionRepository
                .search(userId, keyword == null ? "" : keyword, null)) {
            if (typeFilter.matches(transaction)) {
                transactions.add(transaction);
            }
        }
        SortOption option = sort == null ? SortOption.NEWEST_FIRST : sort;
        transactions.sort(option.getComparator());
        return transactions;
    }

    private Transaction findOwned(Integer userId, Integer transactionId)
            throws ValidationException, EntityNotFoundException {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaksi tidak ditemukan"));
        if (!userId.equals(transaction.getUserId())) {
            throw new ValidationException("Anda tidak memiliki akses terhadap transaksi ini");
        }
        return transaction;
    }

    private void requireId(Integer id) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID tidak valid");
        }
    }

    private void validate(String description, long amount, TransactionType type)
            throws ValidationException {
        if (description == null || description.isBlank()) {
            throw new ValidationException("Keterangan wajib diisi");
        }
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih besar dari nol");
        }
        if (type == null) {
            throw new ValidationException("Jenis transaksi wajib dipilih");
        }
    }
}
