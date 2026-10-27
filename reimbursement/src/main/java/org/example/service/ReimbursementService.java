
package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.Reimbursement;
import org.example.entity.FinanceStatus;
import org.example.repository.ReimbursementRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReimbursementService {

    private final ReimbursementRepository reimbursementRepository;

    public Reimbursement createReimbursement(Reimbursement reimbursement) {
        return reimbursementRepository.save(reimbursement);
    }

    public List<Reimbursement> getAllReimbursements() {
        return reimbursementRepository.findAll();
    }

    public Reimbursement getReimbursementById(Long id) {
        return reimbursementRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Reimbursement not found"));
    }

    public Reimbursement verifyReimbursement(
            Long id, Long verifiedBy, BigDecimal approvedAmount) {

        Reimbursement reimbursement = getReimbursementById(id);

        reimbursement.setVerifiedBy(verifiedBy);
        reimbursement.setApprovedAmount(approvedAmount);
        reimbursement.setFinanceStatus(FinanceStatus.VERIFIED);

        return reimbursementRepository.save(reimbursement);
    }

    public Reimbursement rejectReimbursement(Long id, String reason) {
        Reimbursement reimbursement = getReimbursementById(id);

        reimbursement.setFinanceStatus(FinanceStatus.REJECTED);
        reimbursement.setRejectionReason(reason);

        return reimbursementRepository.save(reimbursement);
    }

    public void deleteReimbursement(Long id) {
        Reimbursement reimbursement = getReimbursementById(id);
        reimbursementRepository.delete(reimbursement);
    }
}

