package org.delcom.ifs25022springbootcashflow.domain.entity;

public class AiGeneratedTransaction {
    private String description;
    private long amount;
    private TransactionType type;

    public AiGeneratedTransaction() {
    }

    public AiGeneratedTransaction(String description, long amount, TransactionType type) {
        this.description = description;
        this.amount = amount;
        this.type = type;
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
}
