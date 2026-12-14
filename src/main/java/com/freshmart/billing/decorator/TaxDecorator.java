package com.freshmart.billing.decorator;

import com.freshmart.billing.TaxPolicy;
import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Step 4 of the bill (the outermost layer). Works out each category's value after the
 * discount from the layers inside it, and adds the tax chosen by the TaxPolicy strategy.
 * Its total is the final payable amount (step 5).
 */
public class TaxDecorator extends BillDecorator {

    private final Map<ProductCategory, BigDecimal> taxes;
    private final BigDecimal totalTax;

    public TaxDecorator(Bill inner, TaxPolicy policy) {
        super(inner);
        Map<ProductCategory, BigDecimal> taxable = new EnumMap<>(ProductCategory.class);
        for (Map.Entry<ProductCategory, BigDecimal> entry : inner.getCategorySubtotals().entrySet()) {
            BigDecimal discount = inner.getCategoryDiscounts().getOrDefault(entry.getKey(), MoneyUtil.ZERO);
            taxable.put(entry.getKey(), entry.getValue().subtract(discount));
        }
        this.taxes = policy.calculateTaxes(taxable);
        BigDecimal sum = MoneyUtil.ZERO;
        for (BigDecimal value : taxes.values()) {
            sum = sum.add(value);
        }
        this.totalTax = sum;
    }

    @Override
    public Map<ProductCategory, BigDecimal> getCategoryTaxes() {
        return Collections.unmodifiableMap(taxes);
    }

    @Override
    public BigDecimal getTotal() {
        return inner.getTotal().add(totalTax);
    }

    @Override
    public String describe() {
        return inner.describe() + "\n" + line("4. Tax", totalTax, getTotal())
                + "\n" + String.format("%-28s %12s   =  %s", "5. Final payable amount", "", MoneyUtil.format(getTotal()));
    }
}
