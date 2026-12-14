package com.freshmart.util;

import com.freshmart.exception.ValidationException;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Merge sort and the input validators. */
public class SortAndValidatorTest {

    /** TC-U01: merge sort orders correctly, keeps equal items stable and handles an empty list. */
    @Test
    public void mergeSortIsCorrectAndStable() {
        List<String> words = Arrays.asList("pear", "fig", "kiwi", "apple", "plum", "date");
        List<String> byLength = SortUtil.mergeSort(words, Comparator.comparingInt(String::length));
        // 3: fig | 4: pear, kiwi, plum, date (original order kept) | 5: apple
        assertEquals(Arrays.asList("fig", "pear", "kiwi", "plum", "date", "apple"), byLength);
        assertTrue(SortUtil.mergeSort(new ArrayList<String>(), Comparator.naturalOrder()).isEmpty());
        assertEquals("input not modified", "pear", words.get(0));
    }

    /** TC-U02: valid NIC formats (old and new) and phone formats are accepted and normalised. */
    @Test
    public void validNicAndPhoneFormats() {
        assertEquals("991234567X", Validator.nic(" 991234567x "));
        assertEquals("200012345678", Validator.nic("200012345678"));
        assertEquals("0771234567", Validator.contactNumber("077-123-4567"));
        assertEquals("0771234567", Validator.contactNumber("+94771234567"));
    }

    /** TC-U03: order quantity boundaries 1 and 100 are accepted; 0 and 101 are rejected. */
    @Test
    public void orderQuantityBoundaries() {
        assertEquals(1, Validator.orderQuantity(1));
        assertEquals(100, Validator.orderQuantity(100));
        for (int bad : new int[]{0, 101, -5}) {
            try {
                Validator.orderQuantity(bad);
                throw new AssertionError("quantity " + bad + " should be rejected");
            } catch (ValidationException expected) {
                // expected
            }
        }
    }
}
