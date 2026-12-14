package com.freshmart.billing.decorator;

import com.freshmart.model.ProductCategory;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Decorator pattern - the component interface. A Bill starts as the plain product total
 * and is wrapped by decorators that each add one step of the final bill calculation:
 * discount, then delivery fee, then tax. Each layer can see the layers inside it.
 */
public interface Bill {

    /** Product value per category (step 1). */
    Map<ProductCategory, BigDecimal> getCategorySubtotals();

    /** Discount per category (step 2); empty until a DiscountDecorator is added. */
    Map<ProductCategory, BigDecimal> getCategoryDiscounts();

    /** Delivery fee (step 3); zero until a DeliveryFeeDecorator is added. */
    BigDecimal getDeliveryFee();

    /** Tax per category (step 4); empty until a TaxDecorator is added. */
    Map<ProductCategory, BigDecimal> getCategoryTaxes();

    /** Running total after this layer (step 5 once every layer is in place). */
    BigDecimal getTotal();

    /** One line per layer, innermost first, e.g. for showing how the bill was built. */
    String describe();
}
