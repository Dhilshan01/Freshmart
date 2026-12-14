package com.freshmart.state;

import com.freshmart.model.OrderStatus;

/** Final state: the customer has received the order. No further changes are allowed. */
public class DeliveredState implements OrderState {

    @Override
    public OrderStatus getStatus() {
        return OrderStatus.DELIVERED;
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
