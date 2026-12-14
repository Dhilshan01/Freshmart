package com.freshmart.exception;

/** Thrown when user input is badly formed (e.g. an invalid NIC or e-mail). */
public class ValidationException extends FreshMartException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
