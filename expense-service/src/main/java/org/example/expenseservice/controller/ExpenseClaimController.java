package org.example.expenseservice.controller;
import jakarta.validation.Valid;

import org.example.expenseservice.Service.ExpenseClaimService;
import org.example.expenseservice.dto.ExpenseClaimRequest;
import org.example.expenseservice.dto.ExpenseClaimResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<List<ExpenseClaimResponse>> getClaimsForManager() {
        return ResponseEntity.ok(expenseClaimService.getClaimsForManager());
    }

    @GetMapping("/manager/{claimId}")
    public ResponseEntity<ExpenseClaimResponse> getClaimForManager(
            @PathVariable Long claimId) {
        return ResponseEntity.ok(
                expenseClaimService.getClaimForManager(claimId));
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
}
