package com.freshmart.billing;

import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/**
 * FreshMart discount rule: when the order's product value EXCEEDS the threshold
 * (LKR 10,000), each category's subtotal is reduced by that category's discount rate.
 * An order of exactly LKR 10,000.00 does not qualify ("exceeds" means strictly greater).
 */
public class ThresholdCategoryDiscountPolicy implements DiscountPolicy {

    public static final BigDecimal DEFAULT_THRESHOLD = new BigDecimal("10000");

    private final BigDecimal threshold;

    public ThresholdCategoryDiscountPolicy() {
        this(DEFAULT_THRESHOLD);
    }

    public ThresholdCategoryDiscountPolicy(BigDecimal threshold) {
        this.threshold = threshold;
    }

    @Override
    public Map<ProductCategory, BigDecimal> calculateDiscounts(Map<ProductCategory, BigDecimal> categorySubtotals,
                                                               BigDecimal productTotal) {
        Map<ProductCategory, BigDecimal> discounts = new EnumMap<>(ProductCategory.class);
        boolean eligible = productTotal.compareTo(threshold) > 0;
        for (Map.Entry<ProductCategory, BigDecimal> entry : categorySubtotals.entrySet()) {
            BigDecimal discount = eligible
                    ? MoneyUtil.round(entry.getValue().multiply(entry.getKey().getDiscountRate()))
                    : MoneyUtil.ZERO;
            discounts.put(entry.getKey(), discount);
        }
        return discounts;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }
}
