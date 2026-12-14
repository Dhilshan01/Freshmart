package com.freshmart.exception;

/** Thrown when a product, customer or order cannot be found by its identifier. */
public class NotFoundException extends FreshMartException {
    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }
}
