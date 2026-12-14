package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Order;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.ShoppingCart;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** The invoice shows every item the brief requires. */
public class InvoiceServiceTest {

    /** TC-I01: invoice has customer details, product lines and every bill figure. */
    @Test
    public void invoiceContainsAllRequiredSections() {
        TestFixture fx = new TestFixture();
        Customer customer = fx.customer();
        Product veg = fx.product("Carrot 1kg", ProductCategory.VEGETABLES, "400.00", 50);
        Product hh = fx.product("Toilet Paper 10 rolls", ProductCategory.HOUSEHOLD_ESSENTIALS, "1800.00", 40);
        ShoppingCart cart = fx.cartWith(veg, 10);           // 4,000
        fx.orderService.addToCart(cart, hh.getProductId(), 4); // 7,200 -> total 11,200
        Order order = fx.orderService.placeOrder(customer, cart, fx.tomorrow(), DeliveryTimeSlot.EVENING);

        String text = fx.invoiceService.render(order.getInvoice());
        String[] expected = {
                "INV-0001", "ORD-0001",
                "Nimal Perera", "991234567V", "0771234567", "nimal@example.com", "Galle Road",   // customer
                "P001", "Carrot 1kg", "Vegetables", "400.00", "Toilet Paper 10 rolls",         // products
                "Product total", "11,200.00",
                "Vegetables 5% of 4,000.00", "-200.00",            // discount 5%
                "Household Essentials 10% of 7,200.00", "-720.00", // discount 10%
                "Delivery fee", "500.00",
                "Vegetables 5% of 3,800.00", "190.00",            // tax on discounted value
                "Household Essentials 10% of 6,480.00", "648.00",
                "FINAL PAYABLE AMOUNT", "LKR 11,618.00"             // 11,200 - 920 + 500 + 838
        };
        for (String part : expected) {
            assertTrue("Invoice should contain '" + part + "'\n" + text, text.contains(part));
        }
    }
}
