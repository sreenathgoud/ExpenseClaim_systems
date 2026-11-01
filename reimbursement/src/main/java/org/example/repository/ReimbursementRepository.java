package org.example.repository;



import org.example.entity.Reimbursement;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReimbursementRepository
        extends JpaRepository<Reimbursement, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select reimbursement from Reimbursement reimbursement "
            + "where reimbursement.reimbursementId = :id")
    Optional<Reimbursement> findByIdForUpdate(@Param("id") Long id);

    Optional<Reimbursement> findByClaimId(Long claimId);
}
