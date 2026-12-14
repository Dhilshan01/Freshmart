package com.freshmart.model;

/** Fixed delivery windows a customer can choose from when placing an order. */
public enum DeliveryTimeSlot {
    MORNING("Morning", "08:00 - 12:00"),
    AFTERNOON("Afternoon", "12:00 - 16:00"),
    EVENING("Evening", "16:00 - 20:00");

    private final String label;
    private final String window;

    DeliveryTimeSlot(String label, String window) {
        this.label = label;
        this.window = window;
    }

    public String getLabel() { return label; }
    public String getWindow() { return window; }

    @Override
    public String toString() {
        return label + " (" + window + ")";
    }
}
