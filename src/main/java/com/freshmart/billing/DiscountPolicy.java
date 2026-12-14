package com.freshmart.billing;

import com.freshmart.model.ProductCategory;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Strategy for step 2 of the bill: works out the discount for each category.
 * Returning a per-category map (rather than one number) lets the tax step
 * apply each category's tax rate to that category's discounted value.
 */
public interface DiscountPolicy {

    /**
     * @param categorySubtotals product value per category before any discount
     * @param productTotal      sum of all category subtotals
     * @return discount per category (zero entries when not eligible)
     */
    Map<ProductCategory, BigDecimal> calculateDiscounts(Map<ProductCategory, BigDecimal> categorySubtotals,
                                                        BigDecimal productTotal);
}
