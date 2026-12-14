package com.freshmart;

import com.freshmart.billing.BillingServiceTest;
import com.freshmart.patterns.DesignPatternTest;
import com.freshmart.service.CustomerServiceTest;
import com.freshmart.service.InvoiceServiceTest;
import com.freshmart.service.OrderServiceTest;
import com.freshmart.service.ProductServiceTest;
import com.freshmart.util.SortAndValidatorTest;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/** Runs every automated test in one go (right-click > Test File in NetBeans). */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        BillingServiceTest.class,
        OrderServiceTest.class,
        ProductServiceTest.class,
        CustomerServiceTest.class,
        InvoiceServiceTest.class,
        SortAndValidatorTest.class,
        DesignPatternTest.class
})
public class AllTests {
}
