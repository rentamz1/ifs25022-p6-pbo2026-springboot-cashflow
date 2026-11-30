package org.delcom.ifs25022springbootcashflow.domain.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.AiGeneratedTransaction;

import java.util.List;

public interface IFinanceAiService {
    List<AiGeneratedTransaction> generateTransactions(String prompt);
}
