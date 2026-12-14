package com.freshmart.model;

import java.math.BigDecimal;

/**
 * The four FreshMart product categories together with their pricing rules (Table 1 of the brief).
 * Keeping the rates inside the enum means each rule lives in exactly one place:
 * changing a rate never requires touching the billing code.
 */
public enum ProductCategory {

    VEGETABLES("Vegetables", "300", "2000", "0.05", "0.05"),
    FRUITS("Fruits", "350", "2500", "0.05", "0.05"),
    DAIRY("Dairy", "400", "3000", "0.08", "0.08"),
    HOUSEHOLD_ESSENTIALS("Household Essentials", "500", "4000", "0.10", "0.10");

    private final String displayName;
    private final BigDecimal deliveryFee;
    private final BigDecimal minimumOrderValue;
    private final BigDecimal discountRate;
    private final BigDecimal taxRate;

    ProductCategory(String displayName, String deliveryFee, String minimumOrderValue,
                    String discountRate, String taxRate) {
        // Strings are used so the BigDecimal values are exact (new BigDecimal(0.05) would not be).
        this.displayName = displayName;
        this.deliveryFee = new BigDecimal(deliveryFee);
        this.minimumOrderValue = new BigDecimal(minimumOrderValue);
        this.discountRate = new BigDecimal(discountRate);
        this.taxRate = new BigDecimal(taxRate);
    }

    public String getDisplayName() { return displayName; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getMinimumOrderValue() { return minimumOrderValue; }
    public BigDecimal getDiscountRate() { return discountRate; }
    public BigDecimal getTaxRate() { return taxRate; }

    /** Short code used when generating product IDs, e.g. VEG-001. */
    public String getIdPrefix() {
        switch (this) {
            case VEGETABLES: return "VEG";
            case FRUITS: return "FRT";
            case DAIRY: return "DRY";
            default: return "HHE";
        }
    }

    @Override
    public String toString() {
        return displayName;
    }
}
