package org.delcom.ifs25022springbootcashflow.adapter.ai;

import org.delcom.ifs25022springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.repository.IFinanceAiService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class InMemoryFinanceAiService implements IFinanceAiService {
    private static final String NUMBER_WORD = "(?:sembilan|delapan|tujuh|enam|lima|empat|tiga|dua|"
            + "sepuluh|sebelas|seratus|seribu|sejuta|semiliar|satu|se|belas|puluh|ratus)"
            + "(?![\\p{L}])";
    private static final String NUMBER_EXPRESSION = "(?:[0-9][0-9.,]*|"
            + NUMBER_WORD + "(?:\\s+" + NUMBER_WORD + ")*)";
    private static final String MAGNITUDE = "(?:miliar|milyar|juta|jt|ribu|rb|k|m)";
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(?i)(?:rp\\s*)?("
            + NUMBER_EXPRESSION + "(?:\\s*" + MAGNITUDE + ")?(?:\\s+"
            + NUMBER_EXPRESSION + "(?:\\s*" + MAGNITUDE + ")?)*)");
    private static final Pattern AMOUNT_TOKEN_PATTERN = Pattern.compile("[0-9][0-9.,]*|[\\p{L}]+");
    private static final Pattern MAGNITUDE_PATTERN = Pattern.compile("(?i)\\b" + MAGNITUDE + "\\b");
    private static final Map<String, Integer> NUMBER_WORD_VALUES = Map.ofEntries(
            Map.entry("satu", 1), Map.entry("se", 1), Map.entry("dua", 2),
            Map.entry("tiga", 3), Map.entry("empat", 4), Map.entry("lima", 5),
            Map.entry("enam", 6), Map.entry("tujuh", 7), Map.entry("delapan", 8),
            Map.entry("sembilan", 9), Map.entry("sepuluh", 10), Map.entry("sebelas", 11));

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        List<AiGeneratedTransaction> result = new ArrayList<>();
        if (prompt == null || prompt.isBlank()) {
            return result;
        }
        for (String entry : prompt.split("[\\r\\n;]+")) {
            Matcher matcher = AMOUNT_PATTERN.matcher(entry);
            if (!matcher.find()) {
                continue;
            }
            String description = entry.substring(0, matcher.start()).trim();
            if (description.isBlank()) {
                description = entry.substring(matcher.end()).trim();
            }
            description = description.replaceAll("^[,.:\\-\\s]+|[,.:\\-\\s]+$", "");
            if (description.isBlank()) {
                continue;
            }
            long amount;
            try {
                amount = parseAmount(matcher.group(1));
            } catch (NumberFormatException | ArithmeticException exception) {
                continue;
            }
            if (amount <= 0) {
                continue;
            }
            String normalized = entry.toLowerCase(Locale.ROOT);
            boolean income = List.of("gaji", "pemasukan", "bonus", "penjualan", "diterima",
                    "income", "salary", "refund").stream().anyMatch(normalized::contains);
            result.add(new AiGeneratedTransaction(description, amount,
                    income ? TransactionType.INCOME : TransactionType.EXPENSE));
        }
        return result;
    }

    private long parseAmount(String expression) {
        boolean hasMagnitude = MAGNITUDE_PATTERN.matcher(expression).find();
        Matcher tokens = AMOUNT_TOKEN_PATTERN.matcher(expression.toLowerCase(Locale.ROOT));
        BigDecimal total = BigDecimal.ZERO;
        List<String> numberTokens = new ArrayList<>();
        while (tokens.find()) {
            String token = tokens.group();
            BigDecimal magnitude = magnitudeValue(token);
            if (magnitude != null) {
                BigDecimal value = parseNumberTokens(numberTokens, hasMagnitude);
                total = total.add(value.signum() == 0 ? magnitude : value.multiply(magnitude));
                numberTokens.clear();
            } else {
                numberTokens.add(token);
            }
        }
        return total.add(parseNumberTokens(numberTokens, hasMagnitude))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private BigDecimal parseNumberTokens(List<String> tokens, boolean hasMagnitude) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal current = BigDecimal.ZERO;
        for (String token : tokens) {
            if (token.matches("[0-9][0-9.,]*")) {
                current = current.add(parseNumericToken(token, hasMagnitude));
                continue;
            }
            Integer value = NUMBER_WORD_VALUES.get(token);
            if (value != null) {
                current = current.add(BigDecimal.valueOf(value));
            } else if ("seratus".equals(token)) {
                total = total.add(BigDecimal.valueOf(100));
            } else if ("puluh".equals(token)) {
                current = current.signum() == 0 ? BigDecimal.TEN : current.multiply(BigDecimal.TEN);
            } else if ("belas".equals(token)) {
                current = current.add(BigDecimal.TEN);
            } else if ("ratus".equals(token)) {
                total = total.add((current.signum() == 0 ? BigDecimal.ONE : current)
                        .multiply(BigDecimal.valueOf(100)));
                current = BigDecimal.ZERO;
            }
        }
        return total.add(current);
    }

    private BigDecimal parseNumericToken(String token, boolean hasMagnitude) {
        String normalized = token;
        if (normalized.contains(".") && normalized.contains(",")) {
            normalized = normalized.replace(".", "").replace(',', '.');
        } else if (normalized.contains(".") || normalized.contains(",")) {
            char separator = normalized.contains(".") ? '.' : ',';
            int separatorIndex = normalized.lastIndexOf(separator);
            int digitsAfterSeparator = normalized.length() - separatorIndex - 1;
            if (hasMagnitude && digitsAfterSeparator > 0 && digitsAfterSeparator <= 2
                    && normalized.indexOf(separator) == separatorIndex) {
                normalized = normalized.replace(',', '.');
            } else {
                normalized = normalized.replace(".", "").replace(",", "");
            }
        }
        return new BigDecimal(normalized);
    }

    private BigDecimal magnitudeValue(String token) {
        return switch (token) {
            case "ribu", "rb", "k", "seribu" -> BigDecimal.valueOf(1_000);
            case "juta", "jt", "m", "sejuta" -> BigDecimal.valueOf(1_000_000);
            case "miliar", "milyar", "semiliar" -> BigDecimal.valueOf(1_000_000_000);
            default -> null;
        };
    }
}
