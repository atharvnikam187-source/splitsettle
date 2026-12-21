package com.splitsettle.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Request and response bodies of the REST API. Amounts go in as rupee strings ("1250.50")
 * and come out as whole paise, so neither side ever does floating-point money maths.
 */
public final class Api {

    private Api() {
    }

    // ---- Requests ----

    public record CreateGroupRequest(
            @NotBlank(message = "Group name is required")
            @Size(max = 80, message = "Group name can be at most 80 characters")
            String name,

            @NotNull(message = "Members are required")
            @Size(min = 2, max = 20, message = "A group needs between 2 and 20 members")
            List<String> members) {
    }

    public record AddExpenseRequest(
            @NotBlank(message = "Description is required")
            @Size(max = 120, message = "Description can be at most 120 characters")
            String description,

            @NotBlank(message = "Amount is required")
            String amount,

            @NotNull(message = "Choose who paid")
            Long paidBy,

            @NotEmpty(message = "Choose at least one person to split with")
            List<Long> participants) {
    }

    public record RecordPaymentRequest(
            @NotNull(message = "Choose who is paying")
            Long from,

            @NotNull(message = "Choose who is being paid")
            Long to,

            @NotBlank(message = "Amount is required")
            String amount) {
    }

    // ---- Responses ----

    public record MemberView(long id, String name) {
    }

    public record GroupSummary(long id, String name, int memberCount, Instant createdAt) {
    }

    public record GroupDetail(long id, String name, List<MemberView> members) {
    }

    public record ShareView(MemberView member, long sharePaise) {
    }

    public record ExpenseView(long id, String kind, String description, long amountPaise,
                              MemberView paidBy, List<ShareView> shares, Instant createdAt) {
    }

    /** Positive netPaise: the member should receive money. Negative: the member should pay. */
    public record BalanceView(MemberView member, long netPaise) {
    }

    public record TransferView(MemberView from, MemberView to, long amountPaise) {
    }

    /**
     * The settle-up plan. {@code unsimplifiedTransferCount} is how many payments it would take if
     * every pair of people settled their own debts directly; {@code transfers} is the simplified plan.
     */
    public record SettlementPlan(List<TransferView> transfers, int transferCount, int unsimplifiedTransferCount) {
    }

    public record ApiError(int status, String error, String message) {
    }
}
