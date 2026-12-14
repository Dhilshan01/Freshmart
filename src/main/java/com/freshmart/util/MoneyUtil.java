package com.freshmart.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;

/**
 * Money helpers. All amounts use BigDecimal rounded to 2 decimal places (HALF_UP),
 * because double arithmetic cannot represent values such as 0.05 exactly.
 */
public final class MoneyUtil {

    public static final BigDecimal ZERO = new BigDecimal("0.00");

    private MoneyUtil() {
    }

    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** Formats an amount as e.g. "LKR 12,345.50". */
    public static String format(BigDecimal amount) {
        return "LKR " + plain(amount);
    }

    /** Formats without the currency label, for table columns. */
    public static String plain(BigDecimal amount) {
        return new DecimalFormat("#,##0.00").format(round(amount));
    }

    /** Formats a rate such as 0.08 as "8%". */
    public static String percent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }
}
