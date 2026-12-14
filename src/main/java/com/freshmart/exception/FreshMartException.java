package com.freshmart.exception;

/**
 * Base type for every error the FreshMart system raises on purpose.
 * The UI layer catches this one type and shows its message to the user,
 * so services never print to the console themselves.
 */
public class FreshMartException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public FreshMartException(String message) {
        super(message);
    }
}
