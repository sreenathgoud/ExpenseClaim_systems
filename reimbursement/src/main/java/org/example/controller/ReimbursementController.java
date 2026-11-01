
package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.ReimbursementRequestDTO;
import org.example.dto.ReimbursementResponseDTO;
import org.example.entity.Reimbursement;
import org.example.service.ReimbursementService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/reimbursements")
@RequiredArgsConstructor
public class ReimbursementController {

    private final ReimbursementService reimbursementService;

    @PostMapping
    public ReimbursementResponseDTO createReimbursement(
            @RequestBody ReimbursementRequestDTO request) {

        Reimbursement reimbursement =
                reimbursementService.createReimbursement(request);

        return convertToDTO(reimbursement);
    }

    @GetMapping
    public List<ReimbursementResponseDTO> getAllReimbursements() {

        List<Reimbursement> reimbursements =
                reimbursementService.getAllReimbursements();

        List<ReimbursementResponseDTO> responseList = new ArrayList<>();

        for (Reimbursement reimbursement : reimbursements) {
            responseList.add(convertToDTO(reimbursement));
        }

        return responseList;
    }

    @GetMapping("/{id}")
    public ReimbursementResponseDTO getReimbursementById(
            @PathVariable Long id) {

        Reimbursement reimbursement =
                reimbursementService.getReimbursementById(id);

        return convertToDTO(reimbursement);
    }

    // Finance verification API
    @PutMapping("/{id}/verify")
    public ReimbursementResponseDTO verifyReimbursement(
            @PathVariable Long id,
            @RequestParam Long verifiedBy,
            @RequestParam BigDecimal approvedAmount) {

        Reimbursement reimbursement =
                reimbursementService.verifyReimbursement(
                        id, verifiedBy, approvedAmount);

        return convertToDTO(reimbursement);
    }

    @PutMapping("/{id}/reject")
    public ReimbursementResponseDTO rejectReimbursement(
            @PathVariable Long id,
            @RequestParam Long verifiedBy,
            @RequestParam String reason) {
        Reimbursement reimbursement =
                reimbursementService.rejectReimbursement(id, verifiedBy, reason);
        return convertToDTO(reimbursement);
    }

    private ReimbursementResponseDTO convertToDTO(
            Reimbursement reimbursement) {

        ReimbursementResponseDTO response = new ReimbursementResponseDTO();

        response.setReimbursementId(reimbursement.getReimbursementId());
        response.setClaimId(reimbursement.getClaimId());
        response.setVerifiedBy(reimbursement.getVerifiedBy());
        response.setFinanceStatus(
                reimbursement.getFinanceStatus().name());
        response.setRejectionReason(reimbursement.getRejectionReason());
        response.setApprovedAmount(reimbursement.getApprovedAmount());
        response.setPaymentStatus(
                reimbursement.getPaymentStatus().name());
        response.setCreatedAt(reimbursement.getCreatedAt());
        response.setPaidAt(reimbursement.getPaidAt());

        return response;
    }
}
