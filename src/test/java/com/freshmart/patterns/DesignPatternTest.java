package com.freshmart.patterns;

import com.freshmart.TestFixture;
import com.freshmart.billing.BillingService;
import com.freshmart.billing.CategoryTaxPolicy;
import com.freshmart.billing.HighestCategoryDeliveryFeePolicy;
import com.freshmart.billing.ThresholdCategoryDiscountPolicy;
import com.freshmart.billing.decorator.Bill;
import com.freshmart.billing.decorator.DeliveryFeeDecorator;
import com.freshmart.billing.decorator.DiscountDecorator;
import com.freshmart.billing.decorator.ProductTotalBill;
import com.freshmart.billing.decorator.TaxDecorator;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderBuilder;
import com.freshmart.model.OrderItem;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.state.CancelledState;
import com.freshmart.state.DeliveredState;
import com.freshmart.state.OutForDeliveryState;
import com.freshmart.state.PackedState;
import com.freshmart.state.PlacedState;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Tests for the Builder, Observer, State and Decorator patterns (Strategy is in BillingServiceTest). */
public class DesignPatternTest {

    private TestFixture fx;
    private Customer customer;
    private Product milk;     // Dairy 580, 100 units
    private Product carrot;   // Vegetables 450, 120 units
    private Product laundry;  // Household 1,250, 50 units
    private Product yoghurt;  // Dairy 90, 300 units

    @Before
    public void setUp() {
        fx = new TestFixture();
        customer = fx.customer();
        milk = fx.product("Fresh Milk 1L", ProductCategory.DAIRY, "580.00", 100);
        carrot = fx.product("Carrot 1kg", ProductCategory.VEGETABLES, "450.00", 120);
        laundry = fx.product("Laundry Powder 1kg", ProductCategory.HOUSEHOLD_ESSENTIALS, "1250.00", 50);
        yoghurt = fx.product("Set Yoghurt 80g", ProductCategory.DAIRY, "90.00", 300);
    }

    private OrderBuilder builder() {
        return new OrderBuilder(BillingService.createDefault(), fx.clock, fx.productRepository::existsById);
    }

    private Order placeMilkOrder() {
        return fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
    }

    // ------------------------------------------------------------------ Builder

    /** TC-DP01: the builder assembles an order step by step and it starts as Placed. */
    @Test
    public void builderCreatesPlacedOrderStepByStep() {
        Order order = builder().forCustomer(customer).addItem(milk, 4).addItem(milk, 2)
                .deliveryDate(fx.tomorrow()).timeSlot(DeliveryTimeSlot.EVENING).build(() -> "ORD-TEST");
        assertEquals("ORD-TEST", order.getOrderId());
        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertTrue(order.getState() instanceof PlacedState);
        assertEquals("same product merged into one line", 1, order.getItems().size());
        assertEquals(6, order.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("3480.00"), order.getBill().getProductTotal());
    }

    /** TC-DP02: the builder refuses to build when a rule fails, and never asks for an ID. */
    @Test
    public void builderValidatesBeforeCreating() {
        String[] failures = {"cart is empty", "Same-day delivery", "Low Stock", "Minimum order value"};
        Product tomato = fx.product("Tomato 500g", ProductCategory.VEGETABLES, "320.00", 8);
        OrderBuilder[] builders = {
                builder().forCustomer(customer).deliveryDate(fx.tomorrow()).timeSlot(DeliveryTimeSlot.MORNING),
                builder().forCustomer(customer).addItem(milk, 10).deliveryDate(TestFixture.TODAY).timeSlot(DeliveryTimeSlot.MORNING),
                builder().forCustomer(customer).addItem(tomato, 7).deliveryDate(fx.tomorrow()).timeSlot(DeliveryTimeSlot.MORNING),
                builder().forCustomer(customer).addItem(milk, 2).deliveryDate(fx.tomorrow()).timeSlot(DeliveryTimeSlot.MORNING),
        };
        for (int i = 0; i < builders.length; i++) {
            try {
                builders[i].build(() -> {
                    throw new AssertionError("ID requested for an invalid order");
                });
                fail("should fail: " + failures[i]);
            } catch (BusinessRuleException e) {
                assertTrue(e.getMessage(), e.getMessage().contains(failures[i]));
            }
        }
    }

    // ------------------------------------------------------------------ State

    /** TC-DP03: each state allows only its own transitions. */
    @Test
    public void statesControlTransitionsAndCancellation() {
        assertTrue(new PlacedState().canCancel());
        assertTrue(new PackedState().canCancel());
        assertFalse(new OutForDeliveryState().canCancel());
        assertFalse(new DeliveredState().canCancel());
        assertFalse(new CancelledState().canCancel());
        assertEquals(OrderStatus.PACKED, new PlacedState().nextState().getStatus());
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, new PackedState().nextState().getStatus());
        assertEquals(OrderStatus.DELIVERED, new OutForDeliveryState().nextState().getStatus());
        assertNull(new DeliveredState().nextState());
        assertNull(new CancelledState().nextState());
    }

    /** TC-DP04: an order's state object changes as it moves through the life-cycle. */
    @Test
    public void orderDelegatesToItsState() {
        Order order = placeMilkOrder();
        assertEquals(OrderStatus.PACKED, order.getNextStatus());
        order.advanceStatus();
        assertTrue(order.getState() instanceof PackedState);
        order.advanceStatus();
        assertTrue(order.getState() instanceof OutForDeliveryState);
        assertFalse("cannot cancel once out for delivery", order.cancel());
        order.advanceStatus();
        assertTrue(order.getState() instanceof DeliveredState);
        assertFalse("no state after Delivered", order.advanceStatus());
        assertNull(order.getNextStatus());
    }

    // ------------------------------------------------------------------ Observer

    /** TC-DP05: the customer is notified when the order is placed and at every change. */
    @Test
    public void customerIsNotifiedOfEveryStatusChange() {
        Order order = placeMilkOrder();
        fx.orderService.advanceOrderStatus(order.getOrderId());
        fx.orderService.advanceOrderStatus(order.getOrderId());
        fx.orderService.advanceOrderStatus(order.getOrderId());
        List<String> notes = customer.getNotifications();
        assertEquals(4, notes.size());
        assertTrue(notes.get(0).contains("has been placed"));
        assertTrue(notes.get(1).contains("from Placed to Packed"));
        assertTrue(notes.get(2).contains("from Packed to Out for Delivery"));
        assertTrue(notes.get(3).contains("from Out for Delivery to Delivered"));
        assertEquals(4, customer.getUnreadCount());
        customer.markNotificationsRead();
        assertEquals(0, customer.getUnreadCount());
    }

    /** TC-DP06: cancelling notifies the customer and the admin activity log; a detached observer hears nothing. */
    @Test
    public void cancellationNotifiesAllObservers() {
        Order order = placeMilkOrder();
        fx.orderService.cancelOrder(customer, order.getOrderId());
        assertTrue(customer.getNotifications().get(1).contains("from Placed to Cancelled"));
        List<String> log = fx.orderService.getActivityLog().getRecentEntries();
        assertEquals(2, log.size());
        assertTrue("newest first", log.get(0).contains("Placed -> Cancelled"));

        Order second = placeMilkOrder();
        second.detach(customer);
        int before = customer.getNotifications().size();
        fx.orderService.advanceOrderStatus(second.getOrderId());
        assertEquals(before, customer.getNotifications().size());
    }

    // ------------------------------------------------------------------ Decorator

    /** TC-DP07: each decorator adds exactly one bill step on top of the layers inside it. */
    @Test
    public void decoratorsAddOneStepEach() {
        List<OrderItem> items = List.of(new OrderItem(yoghurt, 1), new OrderItem(carrot, 80), new OrderItem(laundry, 3));
        Bill base = new ProductTotalBill(items);
        Bill discounted = new DiscountDecorator(base, new ThresholdCategoryDiscountPolicy());
        Bill withFee = new DeliveryFeeDecorator(discounted, new HighestCategoryDeliveryFeePolicy());
        Bill full = new TaxDecorator(withFee, new CategoryTaxPolicy());
        assertEquals(new BigDecimal("39840.00"), base.getTotal());
        assertEquals(new BigDecimal("37657.80"), discounted.getTotal());   // - 2,182.20
        assertEquals(new BigDecimal("38157.80"), withFee.getTotal());      // + 500
        assertEquals(new BigDecimal("40211.92"), full.getTotal());         // + 2,054.12
        assertTrue(full.describe().contains("5. Final payable amount"));
    }

    /** TC-DP08: the decorated bill used by BillingService matches the invoice figures. */
    @Test
    public void billingServiceUsesTheDecoratorChain() {
        List<OrderItem> items = List.of(new OrderItem(yoghurt, 1), new OrderItem(carrot, 80), new OrderItem(laundry, 3));
        BillingService billing = BillingService.createDefault();
        assertTrue(billing.buildBill(items) instanceof TaxDecorator);
        assertEquals(new BigDecimal("40211.92"), billing.calculate(items).getFinalAmount());
    }
}
