package com.splitsettle.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a group's postings into one net balance per member.
 *
 * <p>Positive means the group owes that member money; negative means the member owes the group.
 * Each posting adds the full amount to the payer and subtracts each share from its member,
 * so the balances of a group always add up to exactly zero.
 */
public final class BalanceCalculator {

    private BalanceCalculator() {
    }

    public static Map<Long, Long> netBalances(Collection<Long> memberIds, List<Posting> postings) {
        Map<Long, Long> net = new LinkedHashMap<>();
        for (Long id : memberIds) {
            net.put(id, 0L);
        }
        for (Posting p : postings) {
            long shareTotal = p.shares().values().stream().mapToLong(Long::longValue).sum();
            if (shareTotal != p.amountPaise()) {
                throw new IllegalStateException(
                        "Shares (" + shareTotal + ") do not add up to amount (" + p.amountPaise() + ")");
            }
            net.merge(p.payerId(), p.amountPaise(), Long::sum);
            p.shares().forEach((memberId, share) -> net.merge(memberId, -share, Long::sum));
        }
        return net;
    }
}
