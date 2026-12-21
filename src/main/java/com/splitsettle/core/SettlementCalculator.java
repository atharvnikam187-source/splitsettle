package com.splitsettle.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Works out who pays whom so that every balance reaches zero, using few transfers.
 *
 * <p>Greedy algorithm: repeatedly match the member who is owed the most with the member who owes
 * the most, and move the smaller of the two amounts. Each step clears at least one member, so a
 * group of n members with non-zero balances needs at most n - 1 transfers, instead of one
 * transfer per expense.
 *
 * <p>Finding the true minimum number of transfers is NP-hard (it needs the largest number of
 * subgroups whose balances sum to zero), so the greedy approach is the usual practical choice.
 * It runs in O(n log n).
 */
public final class SettlementCalculator {

    private SettlementCalculator() {
    }

    /** A member's id and how much they are owed or owe, always stored as a positive number. */
    private record Party(long id, long amount) {
    }

    // Largest amount first; ties broken by lower id so the output is always the same.
    private static final Comparator<Party> LARGEST_FIRST =
            Comparator.comparingLong(Party::amount).reversed().thenComparingLong(Party::id);

    public static List<Transfer> settle(Map<Long, Long> netBalances) {
        long total = netBalances.values().stream().mapToLong(Long::longValue).sum();
        if (total != 0) {
            throw new IllegalArgumentException("Balances must add up to zero, but add up to " + total);
        }

        PriorityQueue<Party> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Party> debtors = new PriorityQueue<>(LARGEST_FIRST);
        netBalances.forEach((id, balance) -> {
            if (balance > 0) {
                creditors.add(new Party(id, balance));
            } else if (balance < 0) {
                debtors.add(new Party(id, -balance));
            }
        });

        List<Transfer> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Party creditor = creditors.poll();
            Party debtor = debtors.poll();
            long amount = Math.min(creditor.amount(), debtor.amount());

            transfers.add(new Transfer(debtor.id(), creditor.id(), amount));

            if (creditor.amount() > amount) {
                creditors.add(new Party(creditor.id(), creditor.amount() - amount));
            }
            if (debtor.amount() > amount) {
                debtors.add(new Party(debtor.id(), debtor.amount() - amount));
            }
        }
        return transfers;
    }
}
