package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.NotFoundException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.StockStatus;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Administrator product management, stock status, browsing and searching. */
public class ProductServiceTest {

    private TestFixture fx;

    @Before
    public void setUp() {
        fx = new TestFixture();
        fx.product("Carrot 1kg", ProductCategory.VEGETABLES, "450.00", 120);     // P001
        fx.product("Fresh Milk 1L", ProductCategory.DAIRY, "580.00", 100);        // P002
        fx.product("Milk Powder 400g", ProductCategory.DAIRY, "1350.00", 40);     // P003
        fx.product("Coconut Milk 400ml", ProductCategory.DAIRY, "420.00", 60);    // P004
        fx.product("Set Yoghurt 80g", ProductCategory.DAIRY, "90.00", 300);       // P005
    }

    /** TC-P01: a valid product is added with a generated ID and derived status. */
    @Test
    public void validProductIsAdded() {
        Product p = fx.product("Papaya 1kg", ProductCategory.FRUITS, "300", 60);
        assertEquals("P006", p.getProductId());
        assertEquals(new BigDecimal("300.00"), p.getUnitPrice());
        assertEquals(StockStatus.IN_STOCK, p.getStockStatus());
    }

    /** TC-P02: zero, negative and 3-decimal prices are rejected. */
    @Test
    public void invalidPricesAreRejected() {
        for (String price : new String[]{"0", "-10", "10.555", "1000000.01"}) {
            try {
                fx.product("Bad " + price, ProductCategory.FRUITS, price, 5);
                fail("price " + price + " should be rejected");
            } catch (ValidationException expected) {
                // expected
            }
        }
    }

    /** TC-P03: duplicate name in the same category is rejected (case-insensitive). */
    @Test
    public void duplicateNameInCategoryIsRejected() {
        try {
            fx.product("fresh milk 1l", ProductCategory.DAIRY, "600", 10);
            fail("duplicate should be rejected");
        } catch (BusinessRuleException e) {
            assertTrue(e.getMessage().contains("already exists"));
        }
    }

    /** TC-P04: update changes only the fields given. */
    @Test
    public void updateChangesOnlyGivenFields() {
        Product p = fx.productService.updateProduct("P001", null, null, new BigDecimal("475.50"));
        assertEquals("Carrot 1kg", p.getName());
        assertEquals(ProductCategory.VEGETABLES, p.getCategory());
        assertEquals(new BigDecimal("475.50"), p.getUnitPrice());
    }

    /** TC-P05: removing a product deletes it; unknown IDs give NotFound. */
    @Test
    public void productIsRemoved() {
        fx.productService.removeProduct("P001");
        try {
            fx.productService.getProduct("P001");
            fail("removed product should not be found");
        } catch (NotFoundException expected) {
            // expected
        }
    }

    /** TC-P06: a product in an active order cannot be removed. */
    @Test
    public void productInActiveOrderCannotBeRemoved() {
        Product milk = fx.productService.getProduct("P002");
        fx.orderService.placeOrder(fx.customer(), fx.cartWith(milk, 10), fx.tomorrow(), DeliveryTimeSlot.MORNING);
        try {
            fx.productService.removeProduct("P002");
            fail("should be blocked");
        } catch (BusinessRuleException e) {
            assertTrue(e.getMessage().contains("active order"));
        }
    }

    /** TC-P07: status follows quantity at the boundaries 0 / 1 / 10 / 11. */
    @Test
    public void stockStatusFollowsQuantityBoundaries() {
        assertEquals(StockStatus.OUT_OF_STOCK, fx.productService.updateStockQuantity("P001", 0).getStockStatus());
        assertEquals(StockStatus.LOW_STOCK, fx.productService.updateStockQuantity("P001", 1).getStockStatus());
        assertEquals(StockStatus.LOW_STOCK, fx.productService.updateStockQuantity("P001", 10).getStockStatus());
        assertEquals(StockStatus.IN_STOCK, fx.productService.updateStockQuantity("P001", 11).getStockStatus());
    }

    /** TC-P08: negative stock is rejected. */
    @Test(expected = ValidationException.class)
    public void negativeStockIsRejected() {
        fx.productService.updateStockQuantity("P001", -1);
    }

    /** TC-P09: status can be overridden, but a product with 0 units must stay Out of Stock. */
    @Test
    public void manualStatusOverride() {
        Product p = fx.productService.updateStockStatus("P001", StockStatus.OUT_OF_STOCK);
        assertFalse(p.isOrderable());
        fx.productService.updateStockQuantity("P001", 0);
        try {
            fx.productService.updateStockStatus("P001", StockStatus.IN_STOCK);
            fail("0 units cannot be In Stock");
        } catch (BusinessRuleException expected) {
            // expected
        }
    }

    /** TC-P10: search by exact ID returns just that product, case-insensitively. */
    @Test
    public void searchByIdReturnsSingleProduct() {
        List<Product> results = fx.productService.search("p003");
        assertEquals(1, results.size());
        assertEquals("Milk Powder 400g", results.get(0).getName());
    }

    /** TC-P11: name search is ranked: starts-with before word match before contains. */
    @Test
    public void nameSearchIsRanked() {
        List<Product> results = fx.productService.search("milk");
        assertEquals(3, results.size());
        assertEquals("Milk Powder 400g", results.get(0).getName());   // starts with "milk"
        assertEquals("Coconut Milk 400ml", results.get(1).getName()); // word starts with "milk" (C < F)
        assertEquals("Fresh Milk 1L", results.get(2).getName());
    }

    /** TC-P12: a search with no match returns an empty list; a blank search is rejected. */
    @Test
    public void searchWithNoMatchAndBlankSearch() {
        assertTrue(fx.productService.search("chocolate").isEmpty());
        try {
            fx.productService.search("   ");
            fail("blank search should be rejected");
        } catch (ValidationException expected) {
            // expected
        }
    }

    /** TC-P13: browsing a category sorts by price with merge sort. */
    @Test
    public void browseByCategorySortsByPrice() {
        List<Product> dairy = fx.productService.browseByCategory(ProductCategory.DAIRY, ProductSortOrder.PRICE_LOW_TO_HIGH);
        assertEquals(4, dairy.size());
        assertEquals("Set Yoghurt 80g", dairy.get(0).getName());
        assertEquals("Milk Powder 400g", dairy.get(3).getName());
        List<Product> desc = fx.productService.browseByCategory(ProductCategory.DAIRY, ProductSortOrder.PRICE_HIGH_TO_LOW);
        assertEquals("Milk Powder 400g", desc.get(0).getName());
    }

    /** TC-P14: the inventory report lists every category, including empty ones. */
    @Test
    public void inventoryByCategoryIncludesEmptyCategories() {
        Map<ProductCategory, List<Product>> inventory = fx.productService.getInventoryByCategory();
        assertEquals(4, inventory.size());
        assertEquals(1, inventory.get(ProductCategory.VEGETABLES).size());
        assertEquals(4, inventory.get(ProductCategory.DAIRY).size());
        assertTrue(inventory.get(ProductCategory.FRUITS).isEmpty());
    }
}
