package com.splitsettle.core;

import java.util.Map;

/**
 * One money movement inside a group: {@code payerId} paid {@code amountPaise}, and each entry
 * in {@code shares} is how much of that amount a member owes. Shares must add up to the amount.
 */
public record Posting(long payerId, long amountPaise, Map<Long, Long> shares) {
}
