package com.freshmart.state;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

/**
 * State pattern: one implementation per stage of the order life-cycle.
 * Each state decides what "move to the next stage" and "cancel" mean for an order
 * in that stage, so Order needs no if/else or switch on its status.
 *
 * Life-cycle: Placed -> Packed -> Out for Delivery -> Delivered, or Cancelled
 * from Placed or Packed only (an order cannot be cancelled once it is Out for Delivery).
 */
public interface OrderState {

    /** The status name this state represents. */
    OrderStatus getStatus();

    /** The state that follows in the normal delivery flow, or null when there is none. */
    OrderState nextState();

    /** Whether an order in this state may still be cancelled. */
    boolean canCancel();
}
