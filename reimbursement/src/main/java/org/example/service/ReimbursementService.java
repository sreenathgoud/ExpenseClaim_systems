
package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dto.ReimbursementRequestDTO;
import org.example.exception.FinanceDecisionConflictException;
import org.example.exception.ResourceNotFoundException;
import org.example.entity.FinanceStatus;
import org.example.entity.Reimbursement;
import org.example.repository.ReimbursementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReimbursementService {

    private final ReimbursementRepository reimbursementRepository;

    public Reimbursement createReimbursement(ReimbursementRequestDTO request) {
        if (request == null || request.getClaimId() == null) {
            throw new IllegalArgumentException("Claim ID is required");
        }

        if (request.getClaimId() <= 0) {
            throw new IllegalArgumentException("Claim ID must be positive");
        }
        Reimbursement reimbursement = new Reimbursement();

        reimbursement.setClaimId(request.getClaimId());

        return reimbursementRepository.save(reimbursement);
    }


    public List<Reimbursement> getAllReimbursements() {
        return reimbursementRepository.findAll();
    }

    public Reimbursement getReimbursementById(Long id) {
        return reimbursementRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reimbursement not found with ID: " + id
                        ));
    }

    @Transactional
    public Reimbursement verifyReimbursement(
            Long id, Long verifiedBy, BigDecimal approvedAmount) {

        Reimbursement reimbursement = reimbursementRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reimbursement not found with ID: " + id));
        requirePendingDecision(reimbursement);

        reimbursement.setVerifiedBy(verifiedBy);
        reimbursement.setApprovedAmount(approvedAmount);
        reimbursement.setFinanceStatus(FinanceStatus.VERIFIED);

        return reimbursementRepository.save(reimbursement);
    }

    @Transactional
    public Reimbursement rejectReimbursement(Long id, String reason) {
        Reimbursement reimbursement = reimbursementRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reimbursement not found with ID: " + id));
        requirePendingDecision(reimbursement);

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Rejection reason is required and must not be blank");
        }

        reimbursement.setFinanceStatus(FinanceStatus.REJECTED);
        reimbursement.setRejectionReason(reason.trim());

        return reimbursementRepository.save(reimbursement);
    }

    @Transactional
    public Reimbursement rejectReimbursement(
            Long id, Long verifiedBy, String reason) {
        Reimbursement reimbursement = rejectReimbursement(id, reason);
        reimbursement.setVerifiedBy(verifiedBy);
        return reimbursementRepository.save(reimbursement);
    }

    private void requirePendingDecision(Reimbursement reimbursement) {
        if (reimbursement.getFinanceStatus() != FinanceStatus.PENDING) {
            throw new FinanceDecisionConflictException(
                    "Finance decision has already been made for reimbursement ID: "
                            + reimbursement.getReimbursementId());
        }
    }

    public void deleteReimbursement(Long id) {
        Reimbursement reimbursement = getReimbursementById(id);
        reimbursementRepository.delete(reimbursement);
    }
}
