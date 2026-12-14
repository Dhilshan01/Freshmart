package com.freshmart.ui;

/** Thrown when the user types X at a prompt to abandon the current task. */
public class InputCancelledException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InputCancelledException() {
        super("Cancelled by user");
    }
}
