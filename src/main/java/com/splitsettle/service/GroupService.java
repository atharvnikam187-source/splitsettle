package com.splitsettle.service;

import com.splitsettle.core.BalanceCalculator;
import com.splitsettle.core.EqualSplitter;
import com.splitsettle.core.Money;
import com.splitsettle.core.Posting;
import com.splitsettle.core.SettlementCalculator;
import com.splitsettle.core.Transfer;
import com.splitsettle.domain.Expense;
import com.splitsettle.domain.ExpenseGroup;
import com.splitsettle.domain.ExpenseShare;
import com.splitsettle.domain.Member;
import com.splitsettle.repository.ExpenseGroupRepository;
import com.splitsettle.repository.ExpenseRepository;
import com.splitsettle.web.Api.AddExpenseRequest;
import com.splitsettle.web.Api.BalanceView;
import com.splitsettle.web.Api.CreateGroupRequest;
import com.splitsettle.web.Api.ExpenseView;
import com.splitsettle.web.Api.GroupDetail;
import com.splitsettle.web.Api.GroupSummary;
import com.splitsettle.web.Api.MemberView;
import com.splitsettle.web.Api.RecordPaymentRequest;
import com.splitsettle.web.Api.SettlementPlan;
import com.splitsettle.web.Api.ShareView;
import com.splitsettle.web.Api.TransferView;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class GroupService {

    private final ExpenseGroupRepository groups;
    private final ExpenseRepository expenses;

    public GroupService(ExpenseGroupRepository groups, ExpenseRepository expenses) {
        this.groups = groups;
        this.expenses = expenses;
    }

    // ---- Groups ----

    public GroupDetail createGroup(CreateGroupRequest request) {
        List<String> names = request.members().stream()
                .map(n -> n == null ? "" : n.trim())
                .filter(n -> !n.isEmpty())
                .toList();
        if (names.size() < 2) {
            throw new BadRequestException("A group needs at least 2 members");
        }
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (name.length() > 60) {
                throw new BadRequestException("Member names can be at most 60 characters");
            }
            if (!seen.add(name.toLowerCase(Locale.ROOT))) {
                throw new BadRequestException("Member names must be unique: " + name);
            }
        }

        ExpenseGroup group = new ExpenseGroup(request.name().trim());
        names.forEach(name -> group.addMember(new Member(name)));
        return toDetail(groups.save(group));
    }

    @Transactional(readOnly = true)
    public List<GroupSummary> listGroups() {
        return groups.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(g -> new GroupSummary(g.getId(), g.getName(), g.getMembers().size(), g.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupDetail getGroup(long groupId) {
        return toDetail(findGroup(groupId));
    }

    public void deleteGroup(long groupId) {
        ExpenseGroup group = findGroup(groupId);
        expenses.deleteAll(expenses.findByGroupIdOrderByCreatedAtDescIdDesc(groupId));
        groups.delete(group);
    }

    // ---- Expenses and payments ----

    @Transactional(readOnly = true)
    public List<ExpenseView> listExpenses(long groupId) {
        findGroup(groupId);
        return expenses.findByGroupIdOrderByCreatedAtDescIdDesc(groupId).stream().map(this::expenseView).toList();
    }

    public ExpenseView addExpense(long groupId, AddExpenseRequest request) {
        ExpenseGroup group = findGroup(groupId);
        Map<Long, Member> members = membersById(group);

        long amount = parseAmount(request.amount());
        Member payer = requireMember(members, request.paidBy());
        request.participants().forEach(id -> requireMember(members, id));

        Map<Long, Long> shares;
        try {
            shares = EqualSplitter.split(amount, request.participants());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }

        Expense expense = new Expense(group, Expense.Kind.EXPENSE, request.description().trim(), amount, payer);
        shares.forEach((memberId, share) -> expense.addShare(members.get(memberId), share));
        return expenseView(expenses.save(expense));
    }

    /**
     * Records a settle-up payment. It is stored as an expense paid by the sender whose whole share
     * belongs to the receiver, so the balances update through the same maths as every expense.
     */
    public ExpenseView recordPayment(long groupId, RecordPaymentRequest request) {
        ExpenseGroup group = findGroup(groupId);
        Map<Long, Member> members = membersById(group);

        if (request.from().equals(request.to())) {
            throw new BadRequestException("A member cannot pay themselves");
        }
        Member from = requireMember(members, request.from());
        Member to = requireMember(members, request.to());
        long amount = parseAmount(request.amount());

        String description = from.getName() + " paid " + to.getName();
        Expense payment = new Expense(group, Expense.Kind.PAYMENT, description, amount, from);
        payment.addShare(to, amount);
        return expenseView(expenses.save(payment));
    }

    public void deleteExpense(long groupId, long expenseId) {
        Expense expense = expenses.findByIdAndGroupId(expenseId, groupId)
                .orElseThrow(() -> new NotFoundException("Expense " + expenseId + " not found in this group"));
        expenses.delete(expense);
    }

    // ---- Balances and settle-up ----

    @Transactional(readOnly = true)
    public List<BalanceView> balances(long groupId) {
        ExpenseGroup group = findGroup(groupId);
        Map<Long, Long> net = netBalances(group);
        Map<Long, Member> members = membersById(group);
        return net.entrySet().stream()
                .map(e -> new BalanceView(memberView(members.get(e.getKey())), e.getValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public SettlementPlan settlementPlan(long groupId) {
        ExpenseGroup group = findGroup(groupId);
        Map<Long, Member> members = membersById(group);
        List<Posting> postings = postings(groupId);

        Map<Long, Long> net = BalanceCalculator.netBalances(members.keySet(), postings);
        List<Transfer> transfers = SettlementCalculator.settle(net);

        List<TransferView> views = transfers.stream()
                .map(t -> new TransferView(memberView(members.get(t.fromId())), memberView(members.get(t.toId())), t.amountPaise()))
                .toList();
        return new SettlementPlan(views, views.size(), countPairwiseDebts(postings));
    }

    // ---- Helpers ----

    private Map<Long, Long> netBalances(ExpenseGroup group) {
        return BalanceCalculator.netBalances(membersById(group).keySet(), postings(group.getId()));
    }

    private List<Posting> postings(long groupId) {
        List<Posting> result = new ArrayList<>();
        for (Expense e : expenses.findByGroupIdOrderByCreatedAtDescIdDesc(groupId)) {
            Map<Long, Long> shares = new LinkedHashMap<>();
            for (ExpenseShare s : e.getShares()) {
                shares.merge(s.getMember().getId(), s.getSharePaise(), Long::sum);
            }
            result.add(new Posting(e.getPaidBy().getId(), e.getAmountPaise(), shares));
        }
        return result;
    }

    /**
     * How many payments it would take without simplification: every pair of members settles
     * whatever one still owes the other directly. Used to show what the greedy plan saves.
     */
    static int countPairwiseDebts(List<Posting> postings) {
        Map<String, Long> pairNet = new HashMap<>();
        for (Posting p : postings) {
            p.shares().forEach((memberId, share) -> {
                if (memberId != p.payerId()) {
                    long a = Math.min(memberId, p.payerId());
                    long b = Math.max(memberId, p.payerId());
                    // Positive means the lower id owes the higher id.
                    long signed = memberId == a ? share : -share;
                    pairNet.merge(a + ":" + b, signed, Long::sum);
                }
            });
        }
        return (int) pairNet.values().stream().filter(v -> v != 0).count();
    }

    private ExpenseGroup findGroup(long groupId) {
        return groups.findById(groupId)
                .orElseThrow(() -> new NotFoundException("Group " + groupId + " not found"));
    }

    private static Map<Long, Member> membersById(ExpenseGroup group) {
        return group.getMembers().stream()
                .collect(Collectors.toMap(Member::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private static Member requireMember(Map<Long, Member> members, Long id) {
        Member member = id == null ? null : members.get(id);
        if (member == null) {
            throw new BadRequestException("Member " + id + " is not in this group");
        }
        return member;
    }

    private static long parseAmount(String amount) {
        try {
            return Money.parseRupees(amount);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
    }

    private static MemberView memberView(Member m) {
        return new MemberView(m.getId(), m.getName());
    }

    private GroupDetail toDetail(ExpenseGroup g) {
        return new GroupDetail(g.getId(), g.getName(), g.getMembers().stream().map(GroupService::memberView).toList());
    }

    private ExpenseView expenseView(Expense e) {
        List<ShareView> shares = e.getShares().stream()
                .map(s -> new ShareView(memberView(s.getMember()), s.getSharePaise()))
                .toList();
        return new ExpenseView(e.getId(), e.getKind().name(), e.getDescription(), e.getAmountPaise(),
                memberView(e.getPaidBy()), shares, e.getCreatedAt());
    }
}
