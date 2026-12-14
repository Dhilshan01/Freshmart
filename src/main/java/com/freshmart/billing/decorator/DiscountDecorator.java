package com.freshmart.billing.decorator;

import com.freshmart.billing.DiscountPolicy;
import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;

/**
 * Step 2 of the bill. Wraps the product total and subtracts the category discounts
 * worked out by the DiscountPolicy strategy (zero unless the order is over LKR 10,000).
 */
public class DiscountDecorator extends BillDecorator {

    private final Map<ProductCategory, BigDecimal> discounts;
    private final BigDecimal totalDiscount;

    public DiscountDecorator(Bill inner, DiscountPolicy policy) {
        super(inner);
        this.discounts = policy.calculateDiscounts(inner.getCategorySubtotals(), inner.getTotal());
        BigDecimal sum = MoneyUtil.ZERO;
        for (BigDecimal value : discounts.values()) {
            sum = sum.add(value);
        }
        this.totalDiscount = sum;
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryDiscounts() {
        return Collections.unmodifiableMap(discounts);
    }

    @Override
    public BigDecimal getTotal() {
        return inner.getTotal().subtract(totalDiscount);
    }

    @Override
    public String describe() {
        return inner.describe() + "\n" + line("2. Discount", totalDiscount.negate(), getTotal());
    }
}
