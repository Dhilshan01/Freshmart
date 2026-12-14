package com.freshmart.billing;

import com.freshmart.model.ProductCategory;

import java.math.BigDecimal;
import java.util.Set;

/** Strategy for step 3 of the bill: the delivery fee for the categories in an order. */
public interface DeliveryFeePolicy {

    BigDecimal calculateDeliveryFee(Set<ProductCategory> categoriesInOrder);
}
