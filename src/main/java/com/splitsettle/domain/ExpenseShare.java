package com.splitsettle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** How much one member owes for one expense. */
@Entity
@Table(name = "expense_shares")
public class ExpenseShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id")
    private Expense expense;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(nullable = false)
    private long sharePaise;

    protected ExpenseShare() {
    }

    ExpenseShare(Expense expense, Member member, long sharePaise) {
        this.expense = expense;
        this.member = member;
        this.sharePaise = sharePaise;
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public long getSharePaise() {
        return sharePaise;
    }
}
