package com.freshmart.model;

import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Immutable result of the five-step bill calculation.
 * Per-category figures are kept in EnumMaps (array-backed, ordered by category)
 * so the invoice can show exactly how the discount and tax were worked out.
 */
public class BillBreakdown {

    private final Map<ProductCategory, BigDecimal> categorySubtotals;
    private final Map<ProductCategory, BigDecimal> categoryDiscounts;
    private final Map<ProductCategory, BigDecimal> categoryTaxes;
    private final BigDecimal productTotal;
    private final BigDecimal discount;
    private final BigDecimal deliveryFee;
    private final BigDecimal tax;
    private final BigDecimal finalAmount;

    public BillBreakdown(Map<ProductCategory, BigDecimal> categorySubtotals,
                         Map<ProductCategory, BigDecimal> categoryDiscounts,
                         Map<ProductCategory, BigDecimal> categoryTaxes,
                         BigDecimal deliveryFee) {
        this.categorySubtotals = copy(categorySubtotals);
        this.categoryDiscounts = copy(categoryDiscounts);
        this.categoryTaxes = copy(categoryTaxes);
        this.productTotal = sum(this.categorySubtotals);
        this.discount = sum(this.categoryDiscounts);
        this.tax = sum(this.categoryTaxes);
        this.deliveryFee = MoneyUtil.round(deliveryFee);
        // Step 5: final payable = product total - discount + delivery fee + tax
        this.finalAmount = productTotal.subtract(discount).add(this.deliveryFee).add(tax);
    }

    public boolean isDiscountApplied() {
        return discount.signum() > 0;
    }

    /** Product value of a category after its discount (the amount that was taxed). */
    public BigDecimal getTaxableAmount(ProductCategory category) {
        return categorySubtotals.getOrDefault(category, MoneyUtil.ZERO)
                .subtract(categoryDiscounts.getOrDefault(category, MoneyUtil.ZERO));
    }

    private static Map<ProductCategory, BigDecimal> copy(Map<ProductCategory, BigDecimal> source) {
        Map<ProductCategory, BigDecimal> copy = new EnumMap<>(ProductCategory.class);
        for (Map.Entry<ProductCategory, BigDecimal> entry : source.entrySet()) {
            copy.put(entry.getKey(), MoneyUtil.round(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static BigDecimal sum(Map<ProductCategory, BigDecimal> values) {
        BigDecimal total = MoneyUtil.ZERO;
        for (BigDecimal value : values.values()) {
            total = total.add(value);
        }
        return total;
    }

    public Map<ProductCategory, BigDecimal> getCategorySubtotals() { return categorySubtotals; }
    public Map<ProductCategory, BigDecimal> getCategoryDiscounts() { return categoryDiscounts; }
    public Map<ProductCategory, BigDecimal> getCategoryTaxes() { return categoryTaxes; }
    public BigDecimal getProductTotal() { return productTotal; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getFinalAmount() { return finalAmount; }
}
