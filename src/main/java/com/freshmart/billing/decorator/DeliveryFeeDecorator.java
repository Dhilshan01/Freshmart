package com.freshmart.billing.decorator;

import com.freshmart.billing.DeliveryFeePolicy;

import java.math.BigDecimal;

/**
 * Step 3 of the bill. Wraps the discounted bill and adds the delivery fee chosen by the
 * DeliveryFeePolicy strategy (one fee per order: the highest among its categories).
 */
public class DeliveryFeeDecorator extends BillDecorator {

    private final BigDecimal fee;

    public DeliveryFeeDecorator(Bill inner, DeliveryFeePolicy policy) {
        super(inner);
        this.fee = policy.calculateDeliveryFee(inner.getCategorySubtotals().keySet());
    }

    @Override
    public BigDecimal getDeliveryFee() {
        return fee;
    }

    @Override
    public BigDecimal getTotal() {
        return inner.getTotal().add(fee);
    }

    @Override
    public String describe() {
        return inner.describe() + "\n" + line("3. Delivery fee", fee, getTotal());
    }
}
