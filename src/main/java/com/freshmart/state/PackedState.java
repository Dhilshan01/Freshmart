package com.freshmart.state;

import com.freshmart.model.OrderStatus;

/**
 * The order has been packed in the store (assumed intermediate stage).
 * It has not left yet, so it can still be cancelled.
 */
public class PackedState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.PACKED;
    }

    @Override
    public OrderState nextState() {
        return new OutForDeliveryState();
    }

    @Override
    public boolean canCancel() {
        return true;
    }
}
