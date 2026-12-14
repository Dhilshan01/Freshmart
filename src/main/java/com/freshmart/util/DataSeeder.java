package com.freshmart.util;

import com.freshmart.model.Administrator;
import com.freshmart.service.AdminAuthService;
import com.freshmart.service.CustomerService;
import com.freshmart.service.ProductService;

import java.math.BigDecimal;

import static com.freshmart.model.ProductCategory.DAIRY;
import static com.freshmart.model.ProductCategory.FRUITS;
import static com.freshmart.model.ProductCategory.HOUSEHOLD_ESSENTIALS;
import static com.freshmart.model.ProductCategory.VEGETABLES;

/**
 * Loads sample data at start-up so the system can be demonstrated straight away.
 * Data goes through the normal services, so it is validated like user input.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    public static void seed(ProductService products, CustomerService customers, AdminAuthService admins) {
        admins.addAdministrator(new Administrator("ADM-0001", "admin", "System Administrator",
                "admin@freshmart.lk", "0112345678", "admin123"));

        // Vegetables
        products.addProduct("Carrot 1kg", VEGETABLES, new BigDecimal("450.00"), 120);
        products.addProduct("Leeks 500g", VEGETABLES, new BigDecimal("280.00"), 80);
        products.addProduct("Potato 1kg", VEGETABLES, new BigDecimal("390.00"), 200);
        products.addProduct("Tomato 500g", VEGETABLES, new BigDecimal("320.00"), 8);      // Low Stock
        products.addProduct("Green Beans 500g", VEGETABLES, new BigDecimal("360.00"), 0);  // Out of Stock
        // Fruits
        products.addProduct("Banana (Ambul) 1kg", FRUITS, new BigDecimal("380.00"), 90);
        products.addProduct("Papaya 1kg", FRUITS, new BigDecimal("300.00"), 60);
        products.addProduct("Red Apple 1kg", FRUITS, new BigDecimal("1450.00"), 40);
        products.addProduct("Mango (TJC) 1kg", FRUITS, new BigDecimal("900.00"), 5);       // Low Stock
        // Dairy
        products.addProduct("Fresh Milk 1L", DAIRY, new BigDecimal("580.00"), 100);
        products.addProduct("Set Yoghurt 80g", DAIRY, new BigDecimal("90.00"), 300);
        products.addProduct("Cheddar Cheese 200g", DAIRY, new BigDecimal("1650.00"), 35);
        products.addProduct("Butter 200g", DAIRY, new BigDecimal("1100.00"), 0);           // Out of Stock
        // Household Essentials
        products.addProduct("Dishwash Liquid 500ml", HOUSEHOLD_ESSENTIALS, new BigDecimal("650.00"), 70);
        products.addProduct("Laundry Powder 1kg", HOUSEHOLD_ESSENTIALS, new BigDecimal("1250.00"), 50);
        products.addProduct("Toilet Paper 10 rolls", HOUSEHOLD_ESSENTIALS, new BigDecimal("1800.00"), 45);
        products.addProduct("Floor Cleaner 1L", HOUSEHOLD_ESSENTIALS, new BigDecimal("980.00"), 9); // Low Stock

        customers.register("991234567V", "Nimal Perera", "0771234567",
                "No. 12, Galle Road, Colombo 03", "nimal@example.com", "nimal123");
        customers.register("200012345678", "Ayesha Fernando", "0719876543",
                "45/2, Kandy Road, Kadawatha", "ayesha@example.com", "ayesha123");
    }
}
