package com.freshmart.billing;

import com.freshmart.billing.decorator.Bill;
import com.freshmart.billing.decorator.DeliveryFeeDecorator;
import com.freshmart.billing.decorator.DiscountDecorator;
import com.freshmart.billing.decorator.ProductTotalBill;
import com.freshmart.billing.decorator.TaxDecorator;
import com.freshmart.model.BillBreakdown;
import com.freshmart.model.OrderItem;
import com.freshmart.model.ProductCategory;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the five-step FreshMart bill calculation.
 * Strategy pattern: the discount, delivery fee and tax rules are injected as policy
 * objects, so a rule can be changed (or swapped in a test) without editing this class.
 * Decorator pattern: the bill itself is built in layers (see {@link #buildBill}).
 *
 * <ol>
 *   <li>Product total = sum of (unit price x quantity)</li>
 *   <li>Apply the category discount if eligible</li>
 *   <li>Add the delivery fee</li>
 *   <li>Add tax by category</li>
 *   <li>Final payable amount</li>
 * </ol>
 */
public class BillingService {

    private final DiscountPolicy discountPolicy;
    private final DeliveryFeePolicy deliveryFeePolicy;
    private final TaxPolicy taxPolicy;

    public BillingService(DiscountPolicy discountPolicy, DeliveryFeePolicy deliveryFeePolicy, TaxPolicy taxPolicy) {
        this.discountPolicy = discountPolicy;
        this.deliveryFeePolicy = deliveryFeePolicy;
        this.taxPolicy = taxPolicy;
    }

    /** Wires the standard FreshMart rules. */
    public static BillingService createDefault() {
        return new BillingService(new ThresholdCategoryDiscountPolicy(),
                new HighestCategoryDeliveryFeePolicy(), new CategoryTaxPolicy());
    }

    /**
     * Builds the bill in layers with the Decorator pattern, in the order of the brief:
     * product total, wrapped by discount, wrapped by delivery fee, wrapped by tax.
     * Each layer uses one of the injected Strategy objects for its rule.
     */
    public Bill buildBill(List<OrderItem> items) {
        Bill bill = new ProductTotalBill(items);                     // step 1
        bill = new DiscountDecorator(bill, discountPolicy);          // step 2
        bill = new DeliveryFeeDecorator(bill, deliveryFeePolicy);    // step 3
        bill = new TaxDecorator(bill, taxPolicy);                    // step 4 (total = step 5)
        return bill;
    }

    /** Calculates the full bill for a list of order lines, O(n) for n lines. */
    public BillBreakdown calculate(List<OrderItem> items) {
        Bill bill = buildBill(items);
        return new BillBreakdown(bill.getCategorySubtotals(), bill.getCategoryDiscounts(),
                bill.getCategoryTaxes(), bill.getDeliveryFee());
    }

    /**
     * Minimum order value an order must reach: the highest minimum among its categories
     * (documented assumption for mixed-category orders).
     */
    public BigDecimal minimumOrderValueFor(List<OrderItem> items) {
        BigDecimal minimum = MoneyUtil.ZERO;
        for (ProductCategory category : subtotalsByCategory(items).keySet()) {
            if (category.getMinimumOrderValue().compareTo(minimum) > 0) {
                minimum = category.getMinimumOrderValue();
            }
        }
        return minimum;
    }

    /** Groups line totals by category using an EnumMap (ordered, array-backed). */
    private Map<ProductCategory, BigDecimal> subtotalsByCategory(List<OrderItem> items) {
        Map<ProductCategory, BigDecimal> subtotals = new EnumMap<>(ProductCategory.class);
        for (OrderItem item : items) {
            subtotals.merge(item.getCategory(), item.getLineTotal(), BigDecimal::add);
        }
        return subtotals;
    }
}
