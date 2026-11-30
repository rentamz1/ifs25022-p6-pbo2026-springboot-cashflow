package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.repository.ITransactionRepository;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class InMemoryTransactionRepository extends InMemoryRepository<Transaction, Integer>
        implements ITransactionRepository {
    public InMemoryTransactionRepository() {
        super(Transaction::getId, (transaction, id) -> transaction.setId(id));
    }

    @Override
    public List<Transaction> findByUserId(Integer userId) {
        return values.values().stream()
                .filter(transaction -> transaction.getUserId().equals(userId))
                .sorted(Comparator.comparing(Transaction::getCreatedAt,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Transaction::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public List<Transaction> findByUserIdAndType(Integer userId, TransactionType type) {
        return findByUserId(userId).stream()
                .filter(transaction -> transaction.getType() == type)
                .collect(Collectors.toList());
    }

    @Override
    public List<Transaction> search(Integer userId, String keyword, TransactionType type) {
        String search = keyword == null ? "" : keyword.toLowerCase();
        return findByUserId(userId).stream()
                .filter(transaction -> type == null || transaction.getType() == type)
                .filter(transaction -> search.isBlank()
                        || transaction.getDescription().toLowerCase().contains(search))
                .collect(Collectors.toList());
    }

}
