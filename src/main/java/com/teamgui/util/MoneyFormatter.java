package com.teamgui.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MoneyFormatter {

    private static final BigDecimal THOUSAND = new BigDecimal("1000");
    private static final BigDecimal MILLION = new BigDecimal("1000000");
    private static final BigDecimal BILLION = new BigDecimal("1000000000");
    private static final BigDecimal TRILLION = new BigDecimal("1000000000000");
    private static final BigDecimal QUADRILLION = new BigDecimal("1000000000000000");

    public static String formatShort(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) return "0";
        BigDecimal value = BigDecimal.valueOf(amount).abs();
        String sign = amount < 0 ? "-" : "";

        if (value.compareTo(QUADRILLION) >= 0) {
            return sign + stripTrailingZeros(value.divide(QUADRILLION, 2, RoundingMode.HALF_UP)) + "Q";
        } else if (value.compareTo(TRILLION) >= 0) {
            return sign + stripTrailingZeros(value.divide(TRILLION, 2, RoundingMode.HALF_UP)) + "T";
        } else if (value.compareTo(BILLION) >= 0) {
            return sign + stripTrailingZeros(value.divide(BILLION, 2, RoundingMode.HALF_UP)) + "B";
        } else if (value.compareTo(MILLION) >= 0) {
            return sign + stripTrailingZeros(value.divide(MILLION, 2, RoundingMode.HALF_UP)) + "M";
        } else if (value.compareTo(THOUSAND) >= 0) {
            return sign + stripTrailingZeros(value.divide(THOUSAND, 2, RoundingMode.HALF_UP)) + "K";
        } else {
            return sign + stripTrailingZeros(value.setScale(2, RoundingMode.HALF_UP));
        }
    }

    private static String stripTrailingZeros(BigDecimal bd) {
        bd = bd.stripTrailingZeros();
        if (bd.scale() < 0) {
            bd = bd.setScale(0);
        }
        return bd.toPlainString();
    }

    public static double parseAmount(String input) {
        if (input == null || input.trim().isEmpty()) return -1;
        String clean = input.trim().toLowerCase().replace("$", "").replace(",", "");
        double multiplier = 1.0;

        if (clean.endsWith("k")) {
            multiplier = 1_000.0;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("m")) {
            multiplier = 1_000_000.0;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("b")) {
            multiplier = 1_000_000_000.0;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("t")) {
            multiplier = 1_000_000_000_000.0;
            clean = clean.substring(0, clean.length() - 1);
        }

        try {
            double val = Double.parseDouble(clean) * multiplier;
            return val > 0 ? val : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
