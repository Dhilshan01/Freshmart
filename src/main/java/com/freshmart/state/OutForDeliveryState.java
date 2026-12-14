package com.freshmart.state;

import com.freshmart.model.OrderStatus;

/** The order is on its way to the customer. Business rule: it can no longer be cancelled. */
public class OutForDeliveryState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.OUT_FOR_DELIVERY;
    }

    @Override
    public OrderState nextState() {
        return new DeliveredState();
    }

    @Override
    public boolean canCancel() {
        return false;
    }
}
