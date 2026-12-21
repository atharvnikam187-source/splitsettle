package com.splitsettle.core;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementCalculatorTest {

    @Test
    void everyoneEvenMeansNoTransfers() {
        assertThat(SettlementCalculator.settle(Map.of(1L, 0L, 2L, 0L))).isEmpty();
    }

    @Test
    void oneDebtorOneCreditor() {
        List<Transfer> transfers = SettlementCalculator.settle(Map.of(1L, 50_000L, 2L, -50_000L));
        assertThat(transfers).containsExactly(new Transfer(2L, 1L, 50_000L));
    }

    @Test
    void chainOfDebtsCollapsesToOneTransfer() {
        // A owes B Rs 100 and B owes C Rs 100: only A -> C is needed.
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, -10_000L); // A
        net.put(2L, 0L);       // B
        net.put(3L, 10_000L);  // C
        assertThat(SettlementCalculator.settle(net)).containsExactly(new Transfer(1L, 3L, 10_000L));
    }

    @Test
    void tripExampleNeedsAtMostNMinusOneTransfers() {
        // Four friends; balances in paise.
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, 90_000L);
        net.put(2L, -30_000L);
        net.put(3L, -45_000L);
        net.put(4L, -15_000L);

        List<Transfer> transfers = SettlementCalculator.settle(net);

        assertThat(transfers).hasSizeLessThanOrEqualTo(3);
        assertThat(apply(net, transfers)).allSatisfy((id, balance) -> assertThat(balance).isZero());
    }

    @Test
    void rejectsBalancesThatDoNotSumToZero() {
        assertThatThrownBy(() -> SettlementCalculator.settle(Map.of(1L, 100L, 2L, -50L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @RepeatedTest(200)
    void randomGroupsAlwaysSettleExactlyWithinNMinusOneTransfers() {
        Random random = new Random();
        int n = 2 + random.nextInt(9);
        Map<Long, Long> net = new LinkedHashMap<>();
        long sum = 0;
        for (long id = 1; id < n; id++) {
            long balance = random.nextInt(2_000_001) - 1_000_000;
            net.put(id, balance);
            sum += balance;
        }
        net.put((long) n, -sum);

        List<Transfer> transfers = SettlementCalculator.settle(net);

        long nonZero = net.values().stream().filter(v -> v != 0).count();
        assertThat(transfers.size()).isLessThanOrEqualTo((int) Math.max(0, nonZero - 1));
        assertThat(transfers).allSatisfy(t -> assertThat(t.amountPaise()).isPositive());
        assertThat(apply(net, transfers)).allSatisfy((id, balance) -> assertThat(balance).isZero());
    }

    private static Map<Long, Long> apply(Map<Long, Long> net, List<Transfer> transfers) {
        Map<Long, Long> after = new HashMap<>(net);
        for (Transfer t : new ArrayList<>(transfers)) {
            after.merge(t.fromId(), t.amountPaise(), Long::sum);
            after.merge(t.toId(), -t.amountPaise(), Long::sum);
        }
        return after;
    }
}
