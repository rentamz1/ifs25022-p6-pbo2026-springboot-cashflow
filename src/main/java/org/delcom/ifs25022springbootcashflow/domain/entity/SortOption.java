package org.delcom.ifs25022springbootcashflow.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST_FIRST("Terbaru", Comparator.comparing(Transaction::getCreatedAt).reversed()
            .thenComparing(Transaction::getId, Comparator.nullsLast(Comparator.reverseOrder()))),
    OLDEST_FIRST("Terlama", Comparator.comparing(Transaction::getCreatedAt)
            .thenComparing(Transaction::getId, Comparator.nullsLast(Comparator.naturalOrder()))),
    AMOUNT_HIGHEST("Jumlah Tertinggi", Comparator.comparingLong(Transaction::getAmount).reversed()),
    AMOUNT_LOWEST("Jumlah Terendah", Comparator.comparingLong(Transaction::getAmount)),
    DESCRIPTION_ASC("Keterangan A-Z", Comparator.comparing(Transaction::getDescription,
            String.CASE_INSENSITIVE_ORDER));

    private final String label;
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<Transaction> getComparator() {
        return comparator;
    }

    public Comparator<Transaction> comparator() {
        return comparator;
    }

    public String label() {
        return label;
    }
}
