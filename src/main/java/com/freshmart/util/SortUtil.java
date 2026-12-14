package com.freshmart.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Merge sort used when customers sort a product list (by name or price).
 * Merge sort is chosen because it is stable (products with equal prices keep
 * their ID order) and always O(n log n), with no quadratic worst case.
 */
public final class SortUtil {

    private SortUtil() {
    }

    /** Returns a new sorted list; the input list is not modified. */
    public static <T> List<T> mergeSort(List<T> items, Comparator<? super T> comparator) {
        if (items.size() <= 1) {
            return new ArrayList<>(items);
        }
        int middle = items.size() / 2;
        List<T> left = mergeSort(items.subList(0, middle), comparator);
        List<T> right = mergeSort(items.subList(middle, items.size()), comparator);
        return merge(left, right, comparator);
    }

    /** Merges two sorted lists; "<= 0" takes from the left first, which keeps the sort stable. */
    private static <T> List<T> merge(List<T> left, List<T> right, Comparator<? super T> comparator) {
        List<T> merged = new ArrayList<>(left.size() + right.size());
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            if (comparator.compare(left.get(i), right.get(j)) <= 0) {
                merged.add(left.get(i++));
            } else {
                merged.add(right.get(j++));
            }
        }
        while (i < left.size()) {
            merged.add(left.get(i++));
        }
        while (j < right.size()) {
            merged.add(right.get(j++));
        }
        return merged;
    }
}
