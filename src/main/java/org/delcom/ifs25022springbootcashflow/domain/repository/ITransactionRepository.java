package org.delcom.ifs25022springbootcashflow.domain.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;

import java.util.List;

public interface ITransactionRepository extends IRepository<Transaction, Integer> {
    List<Transaction> findByUserId(Integer userId);
    List<Transaction> findByUserIdAndType(Integer userId, TransactionType type);
    List<Transaction> search(Integer userId, String keyword, TransactionType type);
}
