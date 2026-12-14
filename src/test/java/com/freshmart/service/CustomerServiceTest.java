package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Registration, login and account maintenance. */
public class CustomerServiceTest {

    private TestFixture fx;

    @Before
    public void setUp() {
        fx = new TestFixture();
    }

    /** TC-C01: valid registration; e-mail lower-cased, phone normalised, NIC upper-cased. */
    @Test
    public void validRegistration() {
        Customer c = fx.customerService.register("991234567v", "Nimal Perera", "+94 77 123 4567",
                "No. 12, Galle Road, Colombo 03", "Nimal@Example.com", "nimal123");
        assertEquals("CUS-0001", c.getUserId());
        assertEquals("991234567V", c.getNic());
        assertEquals("0771234567", c.getContactNumber());
        assertEquals("nimal@example.com", c.getEmail());
    }

    /** TC-C02: duplicate NIC is rejected. */
    @Test
    public void duplicateNicIsRejected() {
        fx.customer();
        try {
            fx.customerService.register("991234567V", "Other Person", "0711111111",
                    "Somewhere 123", "other@example.com", "secret1");
            fail("duplicate NIC");
        } catch (BusinessRuleException e) {
            assertTrue(e.getMessage().contains("NIC"));
        }
    }

    /** TC-C03: duplicate e-mail is rejected regardless of letter case. */
    @Test
    public void duplicateEmailIsRejected() {
        fx.customer();
        try {
            fx.customerService.register("881234567X", "Other Person", "0711111111",
                    "Somewhere 123", "NIMAL@example.com", "secret1");
            fail("duplicate e-mail");
        } catch (BusinessRuleException e) {
            assertTrue(e.getMessage().contains("already registered"));
        }
    }

    /** TC-C04..C08: each badly formed field is rejected with a validation error. */
    @Test
    public void invalidFieldsAreRejected() {
        String[][] bad = {
                {"12345678V", "Nimal Perera", "0771234567", "No. 12, Galle Road", "a@b.com", "secret1"},   // NIC 8 digits
                {"99123456789", "Nimal Perera", "0771234567", "No. 12, Galle Road", "a@b.com", "secret1"}, // NIC 11 digits
                {"991234567V", "N1mal", "0771234567", "No. 12, Galle Road", "a@b.com", "secret1"},         // digit in name
                {"991234567V", "Nimal Perera", "771234567", "No. 12, Galle Road", "a@b.com", "secret1"},   // 9-digit phone
                {"991234567V", "Nimal Perera", "0771234567", "Col", "a@b.com", "secret1"},                 // short address
                {"991234567V", "Nimal Perera", "0771234567", "No. 12, Galle Road", "nimal@", "secret1"},   // bad e-mail
                {"991234567V", "Nimal Perera", "0771234567", "No. 12, Galle Road", "a@b.com", "12345"},     // short password
                {"", "Nimal Perera", "0771234567", "No. 12, Galle Road", "a@b.com", "secret1"},             // missing NIC
        };
        for (String[] f : bad) {
            try {
                fx.customerService.register(f[0], f[1], f[2], f[3], f[4], f[5]);
                fail("should reject " + String.join(" | ", f));
            } catch (ValidationException expected) {
                // expected
            }
        }
        assertEquals(0, fx.customerService.countCustomers());
    }

    /** TC-C09: login works with the right password and fails with the wrong one. */
    @Test
    public void login() {
        fx.customer();
        assertEquals("Nimal Perera", fx.customerService.login("nimal@example.com", "nimal123").getFullName());
        try {
            fx.customerService.login("nimal@example.com", "wrong");
            fail("wrong password");
        } catch (ValidationException e) {
            assertEquals("Incorrect e-mail or password.", e.getMessage());
        }
    }

    /** TC-C10: profile update; new e-mail works for login, old one no longer does. */
    @Test
    public void updateProfileChangesEmailIndex() {
        Customer c = fx.customer();
        fx.customerService.updateProfile(c, null, "0712223333", "22 Lake Drive, Kandy", "nimal.p@example.com");
        assertEquals("0712223333", c.getContactNumber());
        assertEquals("22 Lake Drive, Kandy", c.getDeliveryAddress());
        assertEquals(c, fx.customerService.login("nimal.p@example.com", "nimal123"));
        try {
            fx.customerService.login("nimal@example.com", "nimal123");
            fail("old e-mail should not log in");
        } catch (ValidationException expected) {
            // expected
        }
    }

    /** TC-C11: password change requires the current password. */
    @Test
    public void changePasswordNeedsCurrentPassword() {
        Customer c = fx.customer();
        try {
            fx.customerService.changePassword(c, "wrong", "newpass1");
            fail("wrong current password");
        } catch (ValidationException expected) {
            // expected
        }
        fx.customerService.changePassword(c, "nimal123", "newpass1");
        assertEquals(c, fx.customerService.login("nimal@example.com", "newpass1"));
    }

    /** TC-C12: an account with an active order cannot be closed. */
    @Test
    public void accountWithActiveOrderCannotBeClosed() {
        Customer c = fx.customer();
        Product milk = fx.product("Fresh Milk 1L", ProductCategory.DAIRY, "580.00", 100);
        fx.orderService.placeOrder(c, fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        try {
            fx.customerService.deleteAccount(c);
            fail("active order");
        } catch (BusinessRuleException expected) {
            // expected
        }
        assertEquals(1, fx.customerService.countCustomers());
    }
}
