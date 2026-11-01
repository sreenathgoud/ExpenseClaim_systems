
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReimbursementService {

    private final ReimbursementRepository reimbursementRepository;

    @Transactional
    public Reimbursement createReimbursement(ReimbursementRequestDTO request) {
        if (request == null || request.getClaimId() == null || request.getEmployeeId() == null) {
            throw new IllegalArgumentException("Claim ID and employee ID are required");
        }

        if (request.getClaimId() <= 0 || request.getEmployeeId() <= 0) {
            throw new IllegalArgumentException("Claim ID and employee ID must be positive");
        }
        var existingReimbursement = reimbursementRepository.findByClaimId(request.getClaimId());
        if (existingReimbursement.isPresent()) {
            Reimbursement existing = existingReimbursement.get();
            if (existing.getEmployeeId() == null) {
                existing.setEmployeeId(request.getEmployeeId());
                return reimbursementRepository.save(existing);
            }
            if (!existing.getEmployeeId().equals(request.getEmployeeId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A reimbursement already exists for a different employee");
            }
            return existing;
        }
        Reimbursement reimbursement = new Reimbursement();

        reimbursement.setClaimId(request.getClaimId());
        reimbursement.setEmployeeId(request.getEmployeeId());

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

    public Reimbursement getReimbursementByClaimId(Long claimId) {
        return reimbursementRepository.findByClaimId(claimId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reimbursement not found for claim ID: " + claimId));
    }

    @Transactional
    public Reimbursement assignEmployeeOwnerIfMissing(
            Long reimbursementId, Long employeeId) {
        Reimbursement reimbursement = reimbursementRepository.findById(reimbursementId)
                .orElseThrow(() -> new ResourceNotFoundException(
                                "Reimbursement not found with ID: " + reimbursementId));
        if (reimbursement.getEmployeeId() == null) {
            reimbursement.setEmployeeId(employeeId);
            return reimbursementRepository.save(reimbursement);
        }
        if (!reimbursement.getEmployeeId().equals(employeeId)) {
            throw new ResourceNotFoundException(
                    "Reimbursement not found for employee: " + employeeId);
        }
        return reimbursement;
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
