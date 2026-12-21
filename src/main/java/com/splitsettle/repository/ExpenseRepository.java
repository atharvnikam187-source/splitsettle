package com.splitsettle.repository;

import com.splitsettle.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByGroupIdOrderByCreatedAtDescIdDesc(Long groupId);

    Optional<Expense> findByIdAndGroupId(Long id, Long groupId);
}
