package com.freshmart.billing.decorator;

import com.freshmart.model.ProductCategory;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Decorator pattern - the abstract decorator. It wraps another Bill and passes every
 * call through to it; each concrete decorator overrides only the part of the bill it adds.
 */
public abstract class BillDecorator implements Bill {

    protected final Bill inner;

    protected BillDecorator(Bill inner) {
        this.inner = inner;
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategorySubtotals() {
        return inner.getCategorySubtotals();
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryDiscounts() {
        return inner.getCategoryDiscounts();
    }

    @Override
    public BigDecimal getDeliveryFee() {
        return inner.getDeliveryFee();
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryTaxes() {
        return inner.getCategoryTaxes();
    }

    @Override
    public BigDecimal getTotal() {
        return inner.getTotal();
    }

    /** Formats one line of the layer description with the running total after this layer. */
    protected static String line(String label, BigDecimal change, BigDecimal runningTotal) {
        return String.format("%-28s %12s   -> %s", label, com.freshmart.util.MoneyUtil.plain(change),
                com.freshmart.util.MoneyUtil.format(runningTotal));
    }
}
