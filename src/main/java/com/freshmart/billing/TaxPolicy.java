package com.freshmart.billing;

import com.freshmart.model.ProductCategory;

import java.math.BigDecimal;
import java.util.Map;

/** Strategy for step 4 of the bill: tax on the (discounted) product value. */
public interface TaxPolicy {

    /**
     * @param taxableByCategory discounted product value per category
     * @return tax per category
     */
    Map<ProductCategory, BigDecimal> calculateTaxes(Map<ProductCategory, BigDecimal> taxableByCategory);
}
