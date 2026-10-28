package org.example.repository;

import org.example.entity.ClaimApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClaimApprovalRepository extends JpaRepository<ClaimApproval, Long> {
    Optional<ClaimApproval> findByClaimId(Long claimId);
    boolean existsByClaimId(Long claimId);
}
