package com.freshmart.util;

import com.freshmart.exception.ValidationException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Central input validation. Each method either returns the cleaned value
 * or throws a ValidationException whose message the UI shows to the user.
 * Patterns are compiled once and reused.
 */
public final class Validator {

    /** Old NIC: 9 digits + V/X. New NIC: 12 digits. */
    private static final Pattern NIC = Pattern.compile("^(\\d{9}[VX]|\\d{12})$");
    /** Sri Lankan number in local form: 0 followed by 9 digits. */
    private static final Pattern PHONE = Pattern.compile("^0\\d{9}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** Letters, spaces, dots, apostrophes and hyphens; must start with a letter. */
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,59}$");

    public static final BigDecimal MAX_UNIT_PRICE = new BigDecimal("1000000");
    public static final int MAX_ORDER_QUANTITY = 100;
    public static final int MAX_STOCK_QUANTITY = 100000;
    public static final int MIN_PASSWORD_LENGTH = 6;

    private Validator() {
    }

    public static String nic(String input) {
        String value = required(input, "NIC").toUpperCase();
        if (!NIC.matcher(value).matches()) {
            throw new ValidationException("NIC must be 9 digits followed by V or X (e.g. 991234567V) or 12 digits.");
        }
        return value;
    }

    /** Accepts 0771234567, 077 123 4567, 077-123-4567 or +94771234567 and returns 0771234567. */
    public static String contactNumber(String input) {
        String value = required(input, "Contact number").replaceAll("[\\s-]", "");
        if (value.startsWith("+94")) {
            value = "0" + value.substring(3);
        }
        if (!PHONE.matcher(value).matches()) {
            throw new ValidationException("Contact number must be 10 digits starting with 0 (e.g. 0771234567).");
        }
        return value;
    }

    public static String email(String input) {
        String value = required(input, "E-mail").toLowerCase();
        if (!EMAIL.matcher(value).matches()) {
            throw new ValidationException("E-mail address is not valid (e.g. name@example.com).");
        }
        return value;
    }

    public static String fullName(String input) {
        String value = required(input, "Full name").replaceAll("\\s+", " ");
        if (!NAME.matcher(value).matches()) {
            throw new ValidationException("Full name must be 2-60 letters (spaces, . ' - allowed).");
        }
        return value;
    }

    public static String address(String input) {
        String value = required(input, "Delivery address").replaceAll("\\s+", " ");
        if (value.length() < 5 || value.length() > 150) {
            throw new ValidationException("Delivery address must be 5-150 characters.");
        }
        return value;
    }

    public static String password(String input) {
        if (input == null || input.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        return input;
    }

    public static String productName(String input) {
        String value = required(input, "Product name").replaceAll("\\s+", " ");
        if (value.length() < 2 || value.length() > 60) {
            throw new ValidationException("Product name must be 2-60 characters.");
        }
        return value;
    }

    /** Price must be above zero, at most LKR 1,000,000 and have no more than 2 decimal places. */
    public static BigDecimal unitPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new ValidationException("Unit price must be greater than zero.");
        }
        if (price.compareTo(MAX_UNIT_PRICE) > 0) {
            throw new ValidationException("Unit price cannot exceed LKR 1,000,000.");
        }
        if (price.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Unit price can have at most 2 decimal places.");
        }
        return MoneyUtil.round(price);
    }

    public static int orderQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_ORDER_QUANTITY) {
            throw new ValidationException("Quantity must be between 1 and " + MAX_ORDER_QUANTITY + ".");
        }
        return quantity;
    }

    public static int stockQuantity(int quantity) {
        if (quantity < 0 || quantity > MAX_STOCK_QUANTITY) {
            throw new ValidationException("Stock quantity must be between 0 and " + MAX_STOCK_QUANTITY + ".");
        }
        return quantity;
    }

    private static String required(String input, String field) {
        if (input == null || input.trim().isEmpty()) {
            throw new ValidationException(field + " is required.");
        }
        return input.trim();
    }
}
