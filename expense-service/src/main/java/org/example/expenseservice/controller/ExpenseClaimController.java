package org.example.expenseservice.controller;
import jakarta.validation.Valid;

import org.example.expenseservice.Service.ExpenseClaimService;
import org.example.expenseservice.dto.ExpenseClaimRequest;
import org.example.expenseservice.dto.ExpenseClaimResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/expense-claims")
public class ExpenseClaimController {

    private final ExpenseClaimService expenseClaimService;

    public ExpenseClaimController(ExpenseClaimService expenseClaimService) {
        this.expenseClaimService = expenseClaimService;
    }

    @PostMapping
    public ResponseEntity<ExpenseClaimResponse> createClaim(
            @RequestParam Long employeeId,
            @Valid @RequestBody ExpenseClaimRequest request) {

        ExpenseClaimResponse response =
                expenseClaimService.createClaim(employeeId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ExpenseClaimResponse>> getEmployeeClaims(
            @RequestParam Long employeeId) {

        return ResponseEntity.ok(
                expenseClaimService.getEmployeeClaims(employeeId));
    }

    @GetMapping("/manager")
    public ResponseEntity<List<ExpenseClaimResponse>> getClaimsForManager(
            @AuthenticationPrincipal Jwt jwt) {
        if ("ADMIN".equals(jwt.getClaimAsString("role"))) {
            return ResponseEntity.ok(expenseClaimService.getClaimsForAdmin());
        }
        return ResponseEntity.ok(expenseClaimService.getClaimsForManager(managerEmployeeIds(jwt)));
    }

    @GetMapping("/manager/{claimId}")
    public ResponseEntity<ExpenseClaimResponse> getClaimForManager(
            @PathVariable Long claimId,
            @AuthenticationPrincipal Jwt jwt) {
        if ("ADMIN".equals(jwt.getClaimAsString("role"))) {
            return ResponseEntity.ok(expenseClaimService.getClaimForAdmin(claimId));
        }
        return ResponseEntity.ok(
                expenseClaimService.getClaimForManager(claimId, managerEmployeeIds(jwt)));
    }

    @GetMapping("/manager/{claimId}/owner")
    public ResponseEntity<Long> getClaimOwnerForManager(
            @PathVariable Long claimId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(
                expenseClaimService.getClaimOwnerForManager(
                        claimId, managerEmployeeIds(jwt)));
    }

    @GetMapping("/employee/{claimId}/owner")
    public ResponseEntity<Long> getClaimOwnerForEmployee(
            @PathVariable Long claimId,
            @AuthenticationPrincipal Jwt jwt) {
        Long employeeId = longClaim(jwt, "employeeId");
        if (employeeId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The authenticated account has no employee profile");
        }
        return ResponseEntity.ok(
                expenseClaimService.getClaimOwnerForEmployee(claimId, employeeId));
    }

    @GetMapping("/finance/{claimId}")
    public ResponseEntity<ExpenseClaimResponse> getClaimForFinance(
            @PathVariable Long claimId) {
        return ResponseEntity.ok(expenseClaimService.getClaimForFinance(claimId));
    }

    @GetMapping("/{claimId}")
    public ResponseEntity<ExpenseClaimResponse> getClaimById(
            @PathVariable Long claimId,
            @RequestParam Long employeeId) {

        return ResponseEntity.ok(
                expenseClaimService.getClaimById(claimId, employeeId));
    }

    @PutMapping("/{claimId}")
    public ResponseEntity<ExpenseClaimResponse> updateClaim(
            @PathVariable Long claimId,
            @RequestParam Long employeeId,
            @Valid @RequestBody ExpenseClaimRequest request) {

        return ResponseEntity.ok(
                expenseClaimService.updateClaim(
                        claimId, employeeId, request));
    }

    @DeleteMapping("/{claimId}")
    public ResponseEntity<Void> deleteClaim(
            @PathVariable Long claimId,
            @RequestParam Long employeeId) {

        expenseClaimService.deleteClaim(claimId, employeeId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{claimId}/submit")
    public ResponseEntity<ExpenseClaimResponse> submitClaim(
            @PathVariable Long claimId,
            @RequestParam Long employeeId) {

        return ResponseEntity.ok(
                expenseClaimService.submitClaim(claimId, employeeId));
    }

    private List<Long> managerEmployeeIds(Jwt jwt) {
        if (longClaim(jwt, "managerDepartmentId") == null) {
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
}
