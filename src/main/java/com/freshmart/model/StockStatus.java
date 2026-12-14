package com.freshmart.model;

/** Availability of a product as shown to customers and administrators. */
public enum StockStatus {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    /** At or below this quantity (but above zero) a product is automatically flagged Low Stock. */
    public static final int LOW_STOCK_THRESHOLD = 10;

    private final String displayName;

    StockStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Derives the status from a stock quantity.
     * 0 = Out of Stock, 1..threshold = Low Stock, above threshold = In Stock.
     */
    public static StockStatus fromQuantity(int quantity) {
        if (quantity <= 0) {
            return OUT_OF_STOCK;
        }
        return quantity <= LOW_STOCK_THRESHOLD ? LOW_STOCK : IN_STOCK;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
