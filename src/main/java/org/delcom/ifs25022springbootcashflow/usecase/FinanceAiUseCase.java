package org.delcom.ifs25022springbootcashflow.usecase;

import org.delcom.ifs25022springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25022springbootcashflow.domain.repository.ITransactionRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FinanceAiUseCase {
    private final IFinanceAiService financeAiService;
    private final ITransactionRepository transactionRepository;

    public FinanceAiUseCase(IFinanceAiService financeAiService,
                            ITransactionRepository transactionRepository) {
        this.financeAiService = financeAiService;
        this.transactionRepository = transactionRepository;
    }

    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        return financeAiService.generateTransactions(prompt);
    }

    public List<Transaction> saveGeneratedTransactions(Integer userId,
                                                        List<AiGeneratedTransaction> items)
            throws ValidationException {
        if (userId == null || userId <= 0) {
            throw new ValidationException("ID tidak valid");
        }
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada transaksi AI yang dapat disimpan");
        }
        for (AiGeneratedTransaction item : items) {
            validate(item);
        }
        List<Transaction> saved = new ArrayList<>();
        for (AiGeneratedTransaction item : items) {
            saved.add(transactionRepository.save(new Transaction(null, userId,
                    item.getDescription().trim(), item.getAmount(), item.getType(),
                    null, LocalDateTime.now())));
        }
        return saved;
    }

    private void validate(AiGeneratedTransaction item) throws ValidationException {
        if (item == null || item.getDescription() == null || item.getDescription().isBlank()) {
            throw new ValidationException("Keterangan wajib diisi");
        }
        if (item.getAmount() <= 0) {
            throw new ValidationException("Jumlah harus lebih besar dari nol");
        }
        if (item.getType() == null) {
            throw new ValidationException("Jenis transaksi wajib dipilih");
        }
    }
}
