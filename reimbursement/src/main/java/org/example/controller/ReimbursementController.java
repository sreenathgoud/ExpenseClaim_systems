
package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.dto.ReimbursementRequestDTO;
import org.example.dto.ReimbursementResponseDTO;
import org.example.entity.Reimbursement;
import org.example.service.ExpenseClaimClient;
import org.example.service.ReimbursementService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/reimbursements")
@RequiredArgsConstructor
public class ReimbursementController {

    private final ReimbursementService reimbursementService;
    private final ExpenseClaimClient expenseClaimClient;

    @PostMapping
    public ReimbursementResponseDTO createReimbursement(
            @RequestBody ReimbursementRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        if (request == null
                || request.getClaimId() == null
                || request.getClaimId() <= 0
                || request.getEmployeeId() == null
                || request.getEmployeeId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Positive claim and employee IDs are required");
        }
        List<Long> managedEmployeeIds = managedEmployeeIds(jwt);
        if (!managedEmployeeIds.contains(request.getEmployeeId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The reimbursement employee must belong to your assigned department");
        }
        Long claimOwnerId = expenseClaimClient.getClaimOwnerEmployeeId(
                request.getClaimId(), jwt.getTokenValue());
        if (!claimOwnerId.equals(request.getEmployeeId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The employee ID does not own the specified claim");
        }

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

    @GetMapping("/claim/{claimId}")
    public ReimbursementResponseDTO getReimbursementByClaimId(
            @PathVariable Long claimId,
            @AuthenticationPrincipal Jwt jwt) {
        Reimbursement reimbursement = reimbursementService.getReimbursementByClaimId(claimId);
        String role = jwt.getClaimAsString("role");
        if ("EMPLOYEE".equals(role)) {
            Long employeeId = employeeId(jwt);
            if (reimbursement.getEmployeeId() == null) {
                Long claimOwnerId = expenseClaimClient.getEmployeeClaimOwnerEmployeeId(
                        claimId, jwt.getTokenValue());
                if (!employeeId.equals(claimOwnerId)) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Reimbursement not found");
                }
                reimbursement = reimbursementService.assignEmployeeOwnerIfMissing(
                        reimbursement.getReimbursementId(), employeeId);
            }
            if (!employeeId.equals(reimbursement.getEmployeeId())) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Reimbursement not found");
            }
        }
        if ("MANAGER".equals(role)
                && !managedEmployeeIds(jwt).contains(reimbursement.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reimbursement not found");
        }
        return convertToDTO(reimbursement);
    }

    // Finance verification API
    @PutMapping("/{id}/verify")
    public ReimbursementResponseDTO verifyReimbursement(
            @PathVariable Long id,
            @RequestParam BigDecimal approvedAmount,
            @AuthenticationPrincipal Jwt jwt) {

        Reimbursement reimbursement =
                reimbursementService.verifyReimbursement(
                        id, employeeId(jwt), approvedAmount);

        return convertToDTO(reimbursement);
    }

    @PutMapping("/{id}/reject")
    public ReimbursementResponseDTO rejectReimbursement(
            @PathVariable Long id,
            @RequestParam String reason,
            @AuthenticationPrincipal Jwt jwt) {
        Reimbursement reimbursement =
                reimbursementService.rejectReimbursement(id, employeeId(jwt), reason);
        return convertToDTO(reimbursement);
    }

    private Long employeeId(Jwt jwt) {
        Long employeeId = longClaim(jwt, "employeeId");
        if (employeeId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The authenticated account has no employee profile");
        }
        return employeeId;
    }

    private List<Long> managedEmployeeIds(Jwt jwt) {
        if (!"MANAGER".equals(jwt.getClaimAsString("role"))
                || longClaim(jwt, "managerDepartmentId") == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned as a department manager");
        }
        Object claim = jwt.getClaims().get("managedEmployeeIds");
        if (!(claim instanceof List<?> values)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Manager department claims are missing");
        }
        return values.stream()
                .map(value -> value instanceof Number number
                        ? number.longValue()
                        : Long.parseLong(value.toString()))
                .toList();
    }

    private Long longClaim(Jwt jwt, String claimName) {
        Object value = jwt.getClaims().get(claimName);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? null : Long.valueOf(value.toString());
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
