package com.freshmart.state;

import com.freshmart.model.OrderStatus;

/** The order has been accepted and is waiting to be packed. It can still be cancelled. */
public class PlacedState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.PLACED;
    }

    @Override
    public OrderState nextState() {
        return new PackedState();
    }

    @Override
    public boolean canCancel() {
        return true;
    }
}
