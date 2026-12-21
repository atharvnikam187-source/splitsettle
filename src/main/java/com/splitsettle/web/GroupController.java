package com.splitsettle.web;

import com.splitsettle.service.GroupService;
import com.splitsettle.web.Api.AddExpenseRequest;
import com.splitsettle.web.Api.BalanceView;
import com.splitsettle.web.Api.CreateGroupRequest;
import com.splitsettle.web.Api.ExpenseView;
import com.splitsettle.web.Api.GroupDetail;
import com.splitsettle.web.Api.GroupSummary;
import com.splitsettle.web.Api.RecordPaymentRequest;
import com.splitsettle.web.Api.SettlementPlan;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDetail createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return service.createGroup(request);
    }

    @GetMapping
    public List<GroupSummary> listGroups() {
        return service.listGroups();
    }

    @GetMapping("/{groupId}")
    public GroupDetail getGroup(@PathVariable long groupId) {
        return service.getGroup(groupId);
    }

    @DeleteMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable long groupId) {
        service.deleteGroup(groupId);
    }

    @GetMapping("/{groupId}/expenses")
    public List<ExpenseView> listExpenses(@PathVariable long groupId) {
        return service.listExpenses(groupId);
    }

    @PostMapping("/{groupId}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseView addExpense(@PathVariable long groupId, @Valid @RequestBody AddExpenseRequest request) {
        return service.addExpense(groupId, request);
    }

    @DeleteMapping("/{groupId}/expenses/{expenseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(@PathVariable long groupId, @PathVariable long expenseId) {
        service.deleteExpense(groupId, expenseId);
    }

    @PostMapping("/{groupId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseView recordPayment(@PathVariable long groupId, @Valid @RequestBody RecordPaymentRequest request) {
        return service.recordPayment(groupId, request);
    }

    @GetMapping("/{groupId}/balances")
    public List<BalanceView> balances(@PathVariable long groupId) {
        return service.balances(groupId);
    }

    @GetMapping("/{groupId}/settlements")
    public SettlementPlan settlements(@PathVariable long groupId) {
        return service.settlementPlan(groupId);
    }
}
