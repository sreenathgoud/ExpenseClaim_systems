package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ClaimReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimReceiptRepository
        extends JpaRepository<ClaimReceipt, Long> {
    boolean existsByClaimClaimId(Long claimId);
}