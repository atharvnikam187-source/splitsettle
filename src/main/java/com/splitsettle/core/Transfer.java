package com.splitsettle.core;

/** A payment that settles debt: member {@code fromId} pays member {@code toId}. */
public record Transfer(long fromId, long toId, long amountPaise) {
}
