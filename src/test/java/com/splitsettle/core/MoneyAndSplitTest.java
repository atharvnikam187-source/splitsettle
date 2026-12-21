package com.splitsettle.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyAndSplitTest {

    @Test
    void parsesRupeesIntoExactPaise() {
        assertThat(Money.parseRupees("1250")).isEqualTo(125_000L);
        assertThat(Money.parseRupees("1250.5")).isEqualTo(125_050L);
        assertThat(Money.parseRupees(" 0.01 ")).isEqualTo(1L);
        assertThat(Money.parseRupees("99.990")).isEqualTo(9_999L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "0", "-5", "10.123", "100000000.01"})
    void rejectsInvalidAmounts(String text) {
        assertThatThrownBy(() -> Money.parseRupees(text)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void formatsPaiseAsRupees() {
        assertThat(Money.format(125_050L)).isEqualTo("1250.50");
        assertThat(Money.format(-1L)).isEqualTo("-0.01");
    }

    @Test
    void equalSplitNeverLosesAPaisa() {
        Map<Long, Long> shares = EqualSplitter.split(10_000L, List.of(3L, 1L, 2L));
        assertThat(shares).containsExactly(Map.entry(1L, 3_334L), Map.entry(2L, 3_333L), Map.entry(3L, 3_333L));
        assertThat(shares.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(10_000L);
    }

    @Test
    void equalSplitRejectsDuplicateParticipants() {
        assertThatThrownBy(() -> EqualSplitter.split(100L, List.of(1L, 1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void balancesAlwaysSumToZero() {
        // A paid Rs 300 for A, B, C. B paid Rs 90 for B and C.
        List<Posting> postings = List.of(
                new Posting(1L, 30_000L, EqualSplitter.split(30_000L, List.of(1L, 2L, 3L))),
                new Posting(2L, 9_000L, EqualSplitter.split(9_000L, List.of(2L, 3L))));

        Map<Long, Long> net = BalanceCalculator.netBalances(List.of(1L, 2L, 3L), postings);

        assertThat(net).containsEntry(1L, 20_000L).containsEntry(2L, -5_500L).containsEntry(3L, -14_500L);
        assertThat(net.values().stream().mapToLong(Long::longValue).sum()).isZero();
    }
}
