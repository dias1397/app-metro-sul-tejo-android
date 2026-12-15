package com.diasjoao.metrosultejo.data.tariffs;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

public final class TariffPriceFormatter {

    private static final Locale PORTUGUESE_LOCALE = Locale.forLanguageTag("pt-PT");

    private TariffPriceFormatter() {
    }

    public static String format(String price) {
        if (price == null || price.trim().isEmpty()
                || "gratuito".equalsIgnoreCase(price.trim())) {
            return price;
        }

        String normalized = price.trim()
                .replace("€", "")
                .replaceAll("[\\s\\u00A0\\u202F]", "");
        int decimalSeparator = Math.max(normalized.lastIndexOf(','), normalized.lastIndexOf('.'));
        String whole = decimalSeparator < 0
                ? normalized
                : normalized.substring(0, decimalSeparator).replaceAll("[,.]", "");
        String fraction = decimalSeparator < 0
                ? ""
                : normalized.substring(decimalSeparator + 1).replaceAll("[,.]", "");
        String canonical = whole + (fraction.isEmpty() ? "" : "." + fraction);
        if (!canonical.matches("[+-]?\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("Invalid tariff price: " + price);
        }

        NumberFormat formatter = NumberFormat.getCurrencyInstance(PORTUGUESE_LOCALE);
        formatter.setCurrency(Currency.getInstance("EUR"));
        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);
        return formatter.format(new BigDecimal(canonical));
    }
}
