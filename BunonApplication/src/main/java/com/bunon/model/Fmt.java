package com.bunon.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Small helpers that turn numbers into the text shown on screen (Taka amounts and quantities). */
public final class Fmt {

    private Fmt() { }

    public static String taka(double amount) {
        return "৳ " + String.format(Locale.ROOT, "%,.2f", amount);
    }

    public static String taka(BigDecimal amount) {
        return "৳ " + String.format(Locale.ROOT, "%,.2f", amount);
    }

    public static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static String qty(double quantity) {
        return BigDecimal.valueOf(quantity).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
