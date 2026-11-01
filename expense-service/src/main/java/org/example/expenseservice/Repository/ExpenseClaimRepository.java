package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ExpenseClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseClaimRepository
        extends JpaRepository<ExpenseClaim, Long> {

    List<ExpenseClaim> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
    List<ExpenseClaim> findByEmployeeIdInOrderByCreatedAtDesc(List<Long> employeeIds);

    List<ExpenseClaim> findByStatus(ExpenseClaim.ClaimStatus status);
    List<ExpenseClaim> findByStatusOrderBySubmittedAtAsc(
            ExpenseClaim.ClaimStatus status);
    Optional<ExpenseClaim> findByClaimIdAndEmployeeId(
            Long claimId, Long employeeId);

    // Check whether a claim belongs to a particular employee.
    boolean existsByClaimIdAndEmployeeId(
            Long claimId, Long employeeId);

    // Retrieve an employee's claims filtered by status, newest first.
    List<ExpenseClaim> findByEmployeeIdAndStatusOrderByCreatedAtDesc(
            Long employeeId, ExpenseClaim.ClaimStatus status);
}
