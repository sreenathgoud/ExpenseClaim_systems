package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ClaimReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClaimReceiptRepository
        extends JpaRepository<ClaimReceipt, Long> {
    boolean existsByClaimClaimId(Long claimId);

    List<ClaimReceipt> findByClaimClaimId(Long claimId);

    Optional<ClaimReceipt> findByReceiptIdAndClaimClaimId(
            Long receiptId, Long claimId);

}
