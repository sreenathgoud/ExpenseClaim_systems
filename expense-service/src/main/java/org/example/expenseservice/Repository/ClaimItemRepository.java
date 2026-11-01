package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ClaimItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimItemRepository
        extends JpaRepository<ClaimItem, Long> {
    List<ClaimItem> findByClaimClaimId(Long claimId);
}
