package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ExpenseClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseClaimRepository
        extends JpaRepository<ExpenseClaim, Long> {

    List<ExpenseClaim> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<ExpenseClaim> findByStatus(ExpenseClaim.ClaimStatus status);
}
