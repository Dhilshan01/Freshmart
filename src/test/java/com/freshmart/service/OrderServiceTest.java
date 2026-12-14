package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.NotFoundException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.ShoppingCart;
import com.freshmart.model.StockStatus;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Order rules: stock, minimum value, delivery date and slot, cancellation and status flow. */
public class OrderServiceTest {

    private TestFixture fx;
    private Customer customer;
    private Product milk;      // Dairy 580, 100 units (In Stock)
    private Product tomato;    // Vegetables 320, 8 units (Low Stock)
    private Product butter;    // Dairy 1,100, 0 units (Out of Stock)

    @Before
    public void setUp() {
        fx = new TestFixture();
        customer = fx.customer();
        milk = fx.product("Fresh Milk 1L", ProductCategory.DAIRY, "580.00", 100);
        tomato = fx.product("Tomato 500g", ProductCategory.VEGETABLES, "320.00", 8);
        butter = fx.product("Butter 200g", ProductCategory.DAIRY, "1100.00", 0);
    }

    private void expectBusinessRule(Runnable action, String messagePart) {
        try {
            action.run();
            fail("Expected BusinessRuleException containing: " + messagePart);
        } catch (BusinessRuleException e) {
            assertTrue("Message was: " + e.getMessage(), e.getMessage().contains(messagePart));
        }
    }

    /** TC-O01: valid order is placed, stock is reduced and an invoice is issued. */
    @Test
    public void validOrderIsPlacedAndStockReduced() {
        ShoppingCart cart = fx.cartWith(milk, 10); // 5,800 >= Dairy minimum 3,000
        Order order = fx.orderService.placeOrder(customer, cart, fx.tomorrow(), DeliveryTimeSlot.MORNING);
        assertEquals("ORD-0001", order.getOrderId());
        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertEquals(90, milk.getStockQuantity());
        assertNotNull(order.getInvoice());
        assertEquals(1, customer.getOrderHistory().size());
        assertTrue("cart is emptied after checkout", cart.isEmpty());
    }

    /** TC-O02: an order with no products is rejected. */
    @Test
    public void emptyCartIsRejected() {
        expectBusinessRule(() -> fx.orderService.placeOrder(customer, new ShoppingCart(), fx.tomorrow(),
                DeliveryTimeSlot.MORNING), "cart is empty");
    }

    /** TC-O03: Out of Stock product cannot be added. */
    @Test
    public void outOfStockProductCannotBeAdded() {
        expectBusinessRule(() -> fx.cartWith(butter, 1), "Out of Stock");
    }

    /** TC-O04: Low Stock product cannot be ordered (rule: all products must be In Stock). */
    @Test
    public void lowStockProductCannotBeAdded() {
        expectBusinessRule(() -> fx.cartWith(tomato, 1), "Low Stock");
    }

    /** TC-O05: product that goes out of stock after being added blocks checkout. */
    @Test
    public void productThatGoesOutOfStockBlocksCheckout() {
        ShoppingCart cart = fx.cartWith(milk, 10);
        fx.productService.updateStockQuantity(milk.getProductId(), 0);
        expectBusinessRule(() -> fx.orderService.placeOrder(customer, cart, fx.tomorrow(),
                DeliveryTimeSlot.MORNING), "must be In Stock");
        assertEquals("nothing deducted", 0, milk.getStockQuantity());
    }

    /** TC-O06: asking for more units than are in stock is rejected. */
    @Test
    public void quantityAboveStockIsRejected() {
        Product cheese = fx.product("Cheddar 200g", ProductCategory.DAIRY, "1650.00", 12);
        expectBusinessRule(() -> fx.cartWith(cheese, 13), "Only 12 units");
    }

    /** TC-O07: same-day delivery is rejected. */
    @Test
    public void sameDayDeliveryIsRejected() {
        ShoppingCart cart = fx.cartWith(milk, 10);
        expectBusinessRule(() -> fx.orderService.placeOrder(customer, cart, TestFixture.TODAY,
                DeliveryTimeSlot.EVENING), "Same-day delivery");
    }

    /** TC-O08: a past delivery date is rejected. */
    @Test
    public void pastDeliveryDateIsRejected() {
        ShoppingCart cart = fx.cartWith(milk, 10);
        expectBusinessRule(() -> fx.orderService.placeOrder(customer, cart, TestFixture.TODAY.minusDays(1),
                DeliveryTimeSlot.MORNING), "past");
    }

    /** TC-O09: boundary - 14 days ahead is accepted, 15 days ahead is rejected. */
    @Test
    public void deliveryWindowIsFourteenDays() {
        fx.orderService.validateDeliveryDate(TestFixture.TODAY.plusDays(14)); // no exception
        expectBusinessRule(() -> fx.orderService.validateDeliveryDate(TestFixture.TODAY.plusDays(15)),
                "at most 14 days");
    }

    /** TC-O10: delivery date and time slot are both required. */
    @Test
    public void dateAndSlotAreRequired() {
        ShoppingCart cart = fx.cartWith(milk, 10);
        try {
            fx.orderService.placeOrder(customer, cart, null, DeliveryTimeSlot.MORNING);
            fail("date required");
        } catch (ValidationException e) {
            assertTrue(e.getMessage().contains("delivery date"));
        }
        try {
            fx.orderService.placeOrder(customer, cart, fx.tomorrow(), null);
            fail("slot required");
        } catch (ValidationException e) {
            assertTrue(e.getMessage().contains("time slot"));
        }
    }

    /** TC-O11: below the minimum order value is rejected (Dairy minimum 3,000; 5 x 580 = 2,900). */
    @Test
    public void belowMinimumOrderValueIsRejected() {
        ShoppingCart cart = fx.cartWith(milk, 5);
        expectBusinessRule(() -> fx.orderService.placeOrder(customer, cart, fx.tomorrow(),
                DeliveryTimeSlot.MORNING), "Minimum order value");
    }

    /** TC-O12: boundary - exactly the minimum order value is accepted (Veg 2,000). */
    @Test
    public void exactlyMinimumOrderValueIsAccepted() {
        Product carrot = fx.product("Carrot 1kg", ProductCategory.VEGETABLES, "400.00", 50);
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(carrot, 5), fx.tomorrow(),
                DeliveryTimeSlot.AFTERNOON);
        assertEquals(new BigDecimal("2000.00"), order.getBill().getProductTotal());
    }

    /** TC-O13: cancelling a Placed order restores stock. */
    @Test
    public void placedOrderCanBeCancelledAndStockRestored() {
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        fx.orderService.cancelOrder(customer, order.getOrderId());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(100, milk.getStockQuantity());
    }

    /** TC-O14: a Packed order can still be cancelled. */
    @Test
    public void packedOrderCanBeCancelled() {
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        fx.orderService.advanceOrderStatus(order.getOrderId());
        fx.orderService.cancelOrder(customer, order.getOrderId());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    /** TC-O15: an order Out for Delivery cannot be cancelled. */
    @Test
    public void outForDeliveryOrderCannotBeCancelled() {
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        fx.orderService.advanceOrderStatus(order.getOrderId());
        fx.orderService.advanceOrderStatus(order.getOrderId());
        expectBusinessRule(() -> fx.orderService.cancelOrder(customer, order.getOrderId()), "can no longer be cancelled");
        assertEquals(90, milk.getStockQuantity());
    }

    /** TC-O16: a customer cannot cancel someone else's order. */
    @Test
    public void customerCannotCancelAnotherCustomersOrder() {
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        Customer other = fx.otherCustomer();
        try {
            fx.orderService.cancelOrder(other, order.getOrderId());
            fail("should not find another customer's order");
        } catch (NotFoundException e) {
            assertEquals(OrderStatus.PLACED, order.getStatus());
        }
    }

    /** TC-O17: status moves Placed -> Packed -> Out for Delivery -> Delivered, then stops. */
    @Test
    public void statusAdvancesInOrderAndStopsAtDelivered() {
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        assertEquals(OrderStatus.PACKED, fx.orderService.advanceOrderStatus(order.getOrderId()).getStatus());
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, fx.orderService.advanceOrderStatus(order.getOrderId()).getStatus());
        assertEquals(OrderStatus.DELIVERED, fx.orderService.advanceOrderStatus(order.getOrderId()).getStatus());
        expectBusinessRule(() -> fx.orderService.advanceOrderStatus(order.getOrderId()), "already Delivered");
    }

    /** TC-O18: ordering stock down to the threshold turns the product Low Stock automatically. */
    @Test
    public void orderingDownToThresholdMakesProductLowStock() {
        Product cheese = fx.product("Cheddar 200g", ProductCategory.DAIRY, "1650.00", 12);
        fx.orderService.placeOrder(customer, fx.cartWith(cheese, 2), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        assertEquals(10, cheese.getStockQuantity());
        assertEquals(StockStatus.LOW_STOCK, cheese.getStockStatus());
    }

    /** TC-O19: adding the same product twice merges into one cart line. */
    @Test
    public void addingSameProductTwiceMergesLine() {
        ShoppingCart cart = fx.cartWith(milk, 3);
        fx.orderService.addToCart(cart, milk.getProductId(), 4);
        assertEquals(1, cart.size());
        assertEquals(7, cart.quantityOf(milk.getProductId()));
    }

    /** TC-O20: quantity 0 is rejected; the invoice price is frozen at the time of ordering. */
    @Test
    public void zeroQuantityRejectedAndInvoicePriceFrozen() {
        try {
            fx.cartWith(milk, 0);
            fail("quantity 0 must be rejected");
        } catch (ValidationException expected) {
            // expected
        }
        Order order = fx.orderService.placeOrder(customer, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        fx.productService.updateProduct(milk.getProductId(), null, null, new BigDecimal("650.00"));
        assertEquals(new BigDecimal("580.00"), order.getItems().get(0).getUnitPrice());
        assertEquals(new BigDecimal("5800.00"), order.getBill().getProductTotal());
    }
}
