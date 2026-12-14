package com.freshmart.billing;

import com.freshmart.model.BillBreakdown;
import com.freshmart.model.OrderItem;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Bill calculation: the five steps, the discount threshold boundary and mixed categories. */
public class BillingServiceTest {

    private final BillingService billing = BillingService.createDefault();

    private static OrderItem line(ProductCategory category, String price, int quantity) {
        return new OrderItem(new Product("P999", "Test item", category, new BigDecimal(price), 1000), quantity);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected), actual);
    }

    /** TC-B01: single category below threshold, no discount. 5 x 450 = 2,250 veg. */
    @Test
    public void singleCategoryBelowThresholdHasNoDiscount() {
        List<OrderItem> items = List.of(line(ProductCategory.VEGETABLES, "450.00", 5));
        BillBreakdown bill = billing.calculate(items);
        assertMoney("2250.00", bill.getProductTotal());
        assertMoney("0.00", bill.getDiscount());
        assertMoney("300.00", bill.getDeliveryFee());
        assertMoney("112.50", bill.getTax());          // 5% of 2,250
        assertMoney("2662.50", bill.getFinalAmount()); // 2,250 + 300 + 112.50
        assertFalse(bill.isDiscountApplied());
    }

    /** TC-B02: boundary - exactly LKR 10,000 does NOT exceed 10,000, so no discount. */
    @Test
    public void exactlyTenThousandIsNotDiscounted() {
        BillBreakdown bill = billing.calculate(List.of(line(ProductCategory.DAIRY, "1000.00", 10)));
        assertMoney("10000.00", bill.getProductTotal());
        assertMoney("0.00", bill.getDiscount());
        assertMoney("800.00", bill.getTax());           // 8% of 10,000
        assertMoney("11200.00", bill.getFinalAmount()); // 10,000 + 400 + 800
    }

    /** TC-B03: boundary - LKR 10,000.01 exceeds the threshold, so the discount applies. */
    @Test
    public void justOverTenThousandIsDiscounted() {
        List<OrderItem> items = new ArrayList<>();
        items.add(line(ProductCategory.DAIRY, "1000.00", 10));
        items.add(line(ProductCategory.DAIRY, "0.01", 1));
        BillBreakdown bill = billing.calculate(items);
        assertMoney("10000.01", bill.getProductTotal());
        assertMoney("800.00", bill.getDiscount());      // 8% of 10,000.01 = 800.0008 -> 800.00
        assertMoney("736.00", bill.getTax());           // 8% of 9,200.01 = 736.0008 -> 736.00
        assertMoney("10336.01", bill.getFinalAmount()); // 10,000.01 - 800 + 400 + 736
        assertTrue(bill.isDiscountApplied());
    }

    /**
     * TC-B04: mixed categories over the threshold. Each category gets its own discount
     * and tax rate; the delivery fee is the highest category fee (Household, 500).
     * Veg 4,000 | Fruit 3,000 | Dairy 2,000 | Household 3,000 = 12,000.
     */
    @Test
    public void mixedCategoriesUseOwnRatesAndHighestDeliveryFee() {
        List<OrderItem> items = List.of(
                line(ProductCategory.VEGETABLES, "400.00", 10),
                line(ProductCategory.FRUITS, "300.00", 10),
                line(ProductCategory.DAIRY, "500.00", 4),
                line(ProductCategory.HOUSEHOLD_ESSENTIALS, "1000.00", 3));
        BillBreakdown bill = billing.calculate(items);
        assertMoney("12000.00", bill.getProductTotal());
        // discounts: 200 + 150 + 160 + 300
        assertMoney("810.00", bill.getDiscount());
        assertMoney("500.00", bill.getDeliveryFee());
        // tax: 5% of 3,800 + 5% of 2,850 + 8% of 1,840 + 10% of 2,700 = 190 + 142.50 + 147.20 + 270
        assertMoney("749.70", bill.getTax());
        assertMoney("12439.70", bill.getFinalAmount()); // 12,000 - 810 + 500 + 749.70
    }

    /** TC-B05: two categories without discount - fee is the higher of the two (Dairy 400 > Veg 300). */
    @Test
    public void deliveryFeeIsHighestOfCategoriesPresent() {
        BillBreakdown bill = billing.calculate(List.of(
                line(ProductCategory.VEGETABLES, "500.00", 2),
                line(ProductCategory.DAIRY, "500.00", 4)));
        assertMoney("400.00", bill.getDeliveryFee());
        assertMoney("210.00", bill.getTax());           // 5% of 1,000 + 8% of 2,000
        assertMoney("3610.00", bill.getFinalAmount());
    }

    /** TC-B06: minimum order value for a mixed order is the highest category minimum. */
    @Test
    public void minimumOrderValueIsHighestCategoryMinimum() {
        assertMoney("2000", billing.minimumOrderValueFor(List.of(line(ProductCategory.VEGETABLES, "1", 1))));
        assertMoney("4000", billing.minimumOrderValueFor(List.of(
                line(ProductCategory.VEGETABLES, "1", 1), line(ProductCategory.HOUSEHOLD_ESSENTIALS, "1", 1))));
    }

    /** TC-B07: per-category tax is rounded half-up to cents. 3 x 33.33 veg = 99.99 -> 5% = 4.9995 -> 5.00. */
    @Test
    public void taxIsRoundedHalfUpToCents() {
        BillBreakdown bill = billing.calculate(List.of(line(ProductCategory.VEGETABLES, "33.33", 3)));
        assertMoney("5.00", bill.getTax());
    }

    /** TC-B08: a different discount threshold can be injected (Strategy pattern). */
    @Test
    public void discountThresholdIsConfigurable() {
        BillingService custom = new BillingService(new ThresholdCategoryDiscountPolicy(new BigDecimal("1000")),
                new HighestCategoryDeliveryFeePolicy(), new CategoryTaxPolicy());
        BillBreakdown bill = custom.calculate(List.of(line(ProductCategory.FRUITS, "600.00", 2)));
        assertMoney("60.00", bill.getDiscount()); // 5% of 1,200
    }
}
