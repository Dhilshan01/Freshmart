package com.freshmart.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates sequential, human-readable IDs such as P001, CUS-0001, ORD-0001 and INV-0001.
 * One counter per prefix is held in a HashMap.
 */
public class IdGenerator {

    private final Map<String, Integer> counters = new HashMap<>();

    /**
     * @param prefix    e.g. "ORD-"
     * @param digits    zero-padding width
     * @return the next ID for that prefix
     */
    public String next(String prefix, int digits) {
        int value = counters.merge(prefix, 1, Integer::sum);
        return prefix + String.format("%0" + digits + "d", value);
    }
}
