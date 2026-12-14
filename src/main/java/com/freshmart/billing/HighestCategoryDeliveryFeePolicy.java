package com.freshmart.billing;

import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.Set;

/**
 * One order is one delivery, so a single fee is charged: the highest fee among
 * the categories in the order (e.g. an order with Vegetables and Dairy pays the
 * Dairy fee of LKR 400, which covers the chilled handling dairy needs).
 */
public class HighestCategoryDeliveryFeePolicy implements DeliveryFeePolicy {

    @Override
    public BigDecimal calculateDeliveryFee(Set<ProductCategory> categoriesInOrder) {
        BigDecimal highest = MoneyUtil.ZERO;
        for (ProductCategory category : categoriesInOrder) {
            if (category.getDeliveryFee().compareTo(highest) > 0) {
                highest = category.getDeliveryFee();
            }
        }
        return MoneyUtil.round(highest);
    }
}
