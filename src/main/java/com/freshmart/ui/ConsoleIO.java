package com.freshmart.ui;

import com.freshmart.exception.FreshMartException;

import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.Scanner;
import java.util.function.Function;

/**
 * All console input and output goes through this class. Every read method
 * re-prompts until the input is valid, so menus never crash on bad input,
 * and typing X at any prompt cancels the current task.
 * The streams are injected so the UI can also be driven by a script.
 */
public class ConsoleIO {

    public static final String CANCEL_KEY = "X";
    private static final int WIDTH = 80;

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleIO(InputStream in, PrintStream out) {
        this.scanner = new Scanner(in);
        this.out = out;
    }

    // ------------------------------------------------------------------ output

    public void println(String text) {
        out.println(text);
    }

    public void println() {
        out.println();
    }

    /** Boxed section title, e.g. the name of the current menu. */
    public void printHeader(String title) {
        out.println();
        out.println("+" + "-".repeat(WIDTH - 2) + "+");
        int space = WIDTH - 2 - title.length();
        int left = space / 2;
        out.println("|" + " ".repeat(left) + title + " ".repeat(space - left) + "|");
        out.println("+" + "-".repeat(WIDTH - 2) + "+");
    }

    public void printDivider() {
        out.println("-".repeat(WIDTH));
    }

    public void success(String message) {
        out.println("  [OK] " + message);
    }

    public void error(String message) {
        out.println("  [!] " + message);
    }

    public void info(String message) {
        out.println("  [i] " + message);
    }

    // ------------------------------------------------------------------ input

    /** Reads one raw line; throws InputCancelledException when the user types X. */
    public String readLine(String prompt) {
        out.print("  " + prompt + ": ");
        if (!scanner.hasNextLine()) {
            throw new InputClosedException();
        }
        String line = scanner.nextLine().trim();
        if (line.equalsIgnoreCase(CANCEL_KEY)) {
            throw new InputCancelledException();
        }
        return line;
    }

    /** Re-prompts until something non-blank is typed. */
    public String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            error("This field is required.");
        }
    }

    /** Returns null when the user presses Enter, meaning "keep the current value". */
    public String readOptional(String prompt, String currentValue) {
        String value = readLine(prompt + " [" + currentValue + "]");
        return value.isEmpty() ? null : value;
    }

    /**
     * Reads a value and runs it through a validator (normally a Validator method),
     * showing the validator's message and asking again until it passes.
     */
    public <T> T readValidated(String prompt, Function<String, T> validator) {
        while (true) {
            String value = readLine(prompt);
            try {
                return validator.apply(value);
            } catch (FreshMartException e) {
                error(e.getMessage());
            }
        }
    }

    /** Reads a whole number in [min, max]. */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt + " (" + min + "-" + max + ")");
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // falls through to the error message below
            }
            error("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    /** Reads a positive amount such as 450 or 450.50. */
    public BigDecimal readAmount(String prompt) {
        while (true) {
            String value = readLine(prompt).replace(",", "");
            try {
                BigDecimal amount = new BigDecimal(value);
                if (amount.signum() > 0) {
                    return amount;
                }
            } catch (NumberFormatException ignored) {
                // falls through to the error message below
            }
            error("Please enter an amount greater than zero, e.g. 450 or 450.50.");
        }
    }

    /** Like readAmount, but Enter keeps the current value (returns null). */
    public BigDecimal readOptionalAmount(String prompt, String currentValue) {
        while (true) {
            String value = readLine(prompt + " [" + currentValue + "]").replace(",", "");
            if (value.isEmpty()) {
                return null;
            }
            try {
                BigDecimal amount = new BigDecimal(value);
                if (amount.signum() > 0) {
                    return amount;
                }
            } catch (NumberFormatException ignored) {
                // falls through to the error message below
            }
            error("Please enter an amount greater than zero, or press Enter to keep it.");
        }
    }

    /** Y/N question; re-prompts on anything else. */
    public boolean confirm(String question) {
        while (true) {
            String value = readLine(question + " (Y/N)");
            if (value.equalsIgnoreCase("Y") || value.equalsIgnoreCase("YES")) {
                return true;
            }
            if (value.equalsIgnoreCase("N") || value.equalsIgnoreCase("NO")) {
                return false;
            }
            error("Please answer Y or N.");
        }
    }

    /** Lets the user pick one value of an enum from a numbered list. */
    public <E extends Enum<E>> E chooseEnum(String prompt, E[] values) {
        for (int i = 0; i < values.length; i++) {
            out.println("    " + (i + 1) + ". " + values[i]);
        }
        return values[readInt(prompt, 1, values.length) - 1];
    }
}
