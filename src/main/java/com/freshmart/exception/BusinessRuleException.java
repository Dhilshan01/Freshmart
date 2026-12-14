package com.freshmart.exception;

/**
 * Thrown when well-formed input breaks a FreshMart business rule,
 * e.g. ordering an out-of-stock product or cancelling an order that is out for delivery.
 */
public class BusinessRuleException extends FreshMartException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
