package com.splitsettle.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Splits an amount equally without losing a single paisa.
 *
 * <p>Rs 100 split three ways is 3333 + 3333 + 3334 paise, not 3333.33 each. The leftover
 * paise go one each to the participants with the lowest ids, so the result is deterministic
 * and the shares always add up to exactly the original amount.
 */
public final class EqualSplitter {

    private EqualSplitter() {
    }

    /**
     * @param amountPaise    total to split, greater than zero
     * @param participantIds who shares the cost; must be non-empty and contain no duplicates
     * @return share per participant in ascending id order; values sum to {@code amountPaise}
     */
    public static Map<Long, Long> split(long amountPaise, List<Long> participantIds) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("At least one participant is required");
        }
        List<Long> sorted = new ArrayList<>(participantIds);
        sorted.sort(Long::compare);
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i).equals(sorted.get(i - 1))) {
                throw new IllegalArgumentException("Participants must not repeat");
            }
        }

        int n = sorted.size();
        long base = amountPaise / n;
        long remainder = amountPaise % n;

        Map<Long, Long> shares = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            shares.put(sorted.get(i), base + (i < remainder ? 1 : 0));
        }
        return shares;
    }
}
