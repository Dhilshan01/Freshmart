package com.freshmart.model;

/**
 * The names of the stages an order can be in, used for display, storage and look-ups.
 * The rules for moving between stages are NOT here: they belong to the State classes
 * in the state package (State pattern), so each stage decides its own transitions.
 */
public enum OrderStatus {
    PLACED("Placed"),
    PACKED("Packed"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    private final String displayName;

    OrderStatus(String displayName) {
        this.displayName = displayName;
    }

    /** True for orders that are finished and can no longer change. */
    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
