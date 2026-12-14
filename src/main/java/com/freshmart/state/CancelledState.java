package com.freshmart.state;

import com.freshmart.model.OrderStatus;

/** Final state: the order was cancelled before it went out for delivery. */
public class CancelledState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.CANCELLED;
    }

    @Override
    public OrderState nextState() {
        return null;
    }

    @Override
    public boolean canCancel() {
        return false;
    }
}
