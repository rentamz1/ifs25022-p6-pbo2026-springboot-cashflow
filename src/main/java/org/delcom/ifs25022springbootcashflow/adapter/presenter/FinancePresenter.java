package org.delcom.ifs25022springbootcashflow.adapter.presenter;

import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;

import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class FinancePresenter {
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FinancePresenter() {
    }

    public static String formatTransaction(Transaction transaction) {
        String type = transaction.getType() == TransactionType.INCOME
                ? "Pemasukan" : "Pengeluaran";
        return "[" + transaction.getId() + "] " + transaction.getDescription()
                + " | Rp " + formatAmount(transaction.getAmount()) + " | [" + type + "]";
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME_FORMAT);
    }

    public static String formatBalance(long balance) {
        return "Saldo: Rp " + formatAmount(balance);
    }

    public static String formatAmount(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        format.setGroupingUsed(true);
        return format.format(amount);
    }
}
