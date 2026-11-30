package org.delcom.ifs25022springbootcashflow.domain.entity;

public enum TransactionTypeFilter {
    ALL("Semua", null),
    INCOME("Pemasukan", TransactionType.INCOME),
    EXPENSE("Pengeluaran", TransactionType.EXPENSE);

    private final String label;
    private final TransactionType type;

    TransactionTypeFilter(String label, TransactionType type) {
        this.label = label;
        this.type = type;
    }

    public String label() {
        return label;
    }

    public boolean matches(Transaction tx) {
        return tx != null && (type == null || tx.getType() == type);
    }
}
