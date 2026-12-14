package com.freshmart.ui;

/** Thrown when the input stream ends (e.g. a scripted test run has no more lines). */
public class InputClosedException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InputClosedException() {
        super("Input stream closed");
    }
}
