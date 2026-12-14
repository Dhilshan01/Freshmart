package com.freshmart.billing.decorator;

import com.freshmart.model.OrderItem;
import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Decorator pattern - the concrete component (the innermost layer).
 * Step 1 of the bill: product total = sum of (unit price x quantity), grouped by category
 * in one pass over the order lines.
 */
public class ProductTotalBill implements Bill {

    private final Map<ProductCategory, BigDecimal> subtotals = new EnumMap<>(ProductCategory.class);
    private final BigDecimal productTotal;

    public ProductTotalBill(List<OrderItem> items) {
        BigDecimal total = MoneyUtil.ZERO;
        for (OrderItem item : items) {
            subtotals.merge(item.getCategory(), item.getLineTotal(), BigDecimal::add);
            total = total.add(item.getLineTotal());
        }
        this.productTotal = MoneyUtil.round(total);
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategorySubtotals() {
        return Collections.unmodifiableMap(subtotals);
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryDiscounts() {
        return Collections.emptyMap();
    }

    @Override
    public BigDecimal getDeliveryFee() {
        return MoneyUtil.ZERO;
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryTaxes() {
        return Collections.emptyMap();
    }

    @Override
    public BigDecimal getTotal() {
        return productTotal;
    }

    @Override
    public String describe() {
        return String.format("%-28s %12s   -> %s", "1. Product total", MoneyUtil.plain(productTotal),
                MoneyUtil.format(productTotal));
    }
}
