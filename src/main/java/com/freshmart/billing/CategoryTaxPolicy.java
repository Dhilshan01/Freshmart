package com.freshmart.billing;

import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * Applies each category's own tax rate to that category's discounted product value.
 * Tax is rounded per category, so the invoice total equals the sum of the
 * per-category figures a customer can check by hand.
 * The delivery fee is a service charge and is not taxed (documented assumption).
 */
public class CategoryTaxPolicy implements TaxPolicy {

    @Override
    public Map<ProductCategory, BigDecimal> calculateTaxes(Map<ProductCategory, BigDecimal> taxableByCategory) {
        Map<ProductCategory, BigDecimal> taxes = new EnumMap<>(ProductCategory.class);
        for (Map.Entry<ProductCategory, BigDecimal> entry : taxableByCategory.entrySet()) {
            taxes.put(entry.getKey(), MoneyUtil.round(entry.getValue().multiply(entry.getKey().getTaxRate())));
        }
        return taxes;
    }
}
