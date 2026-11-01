
package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.Repository.ClaimReceiptRepository;

import org.example.expenseservice.dto.*;
import org.example.expenseservice.entity.ExpenseClaim;
import org.example.expenseservice.entity.ClaimItem;
import org.example.expenseservice.entity.ExpenseCategory;

import org.example.expenseservice.Exception.ResourceNotFoundException;
import org.example.expenseservice.Exception.BusinessConflictException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.Map;

@Service
public class ExpenseClaimService {

    private final ExpenseClaimRepository expenseClaimRepository;
    private final ExpenseCategoryRepository expenseCategoryRepository;
    private final ClaimReceiptRepository claimReceiptRepository;
    private final ClaimReceiptService claimReceiptService;

    public ExpenseClaimService(
            ExpenseClaimRepository expenseClaimRepository,
            ExpenseCategoryRepository expenseCategoryRepository,
            ClaimReceiptRepository claimReceiptRepository,
            ClaimReceiptService claimReceiptService) {

        this.expenseClaimRepository = expenseClaimRepository;
        this.expenseCategoryRepository = expenseCategoryRepository;
        this.claimReceiptRepository = claimReceiptRepository;
        this.claimReceiptService = claimReceiptService;
    }

    // Create a new expense claim
    @Transactional
    public ExpenseClaimResponse createClaim(
            Long employeeId,
            ExpenseClaimRequest request) {

        validateClaimItems(request);
        validateDuplicateItems(request.getItems());

        ExpenseClaim claim = new ExpenseClaim();

        claim.setEmployeeId(employeeId);
        claim.setClaimDescription(request.getClaimDescription());
        claim.setClaimDate(request.getClaimDate());
        claim.setStatus(ExpenseClaim.ClaimStatus.DRAFT);

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (ExpenseClaimItemRequest itemRequest : request.getItems()) {

            ExpenseCategory category =
                    getActiveCategory(itemRequest.getCategoryId());

            ClaimItem item = new ClaimItem();

            item.setCategory(category);
            item.setDescription(itemRequest.getDescription());
            item.setAmount(itemRequest.getAmount());
            item.setExpenseDate(itemRequest.getExpenseDate());

            claim.addItem(item);

            totalAmount = totalAmount.add(itemRequest.getAmount());
        }

        if (totalAmount.compareTo(new BigDecimal("1000000.00")) > 0) {
            throw new IllegalArgumentException(
                    "Total claim amount cannot exceed 1000000");
        }

        claim.setClaimAmount(totalAmount);

        ExpenseClaim savedClaim = expenseClaimRepository.save(claim);

        return mapToResponse(savedClaim);
    }

    // Get all claims belonging to an employee
    @Transactional(readOnly = true)
    public List<ExpenseClaimResponse> getEmployeeClaims(Long employeeId) {

        List<ExpenseClaim> claims =
                expenseClaimRepository
                        .findByEmployeeIdOrderByCreatedAtDesc(employeeId);

        return claims.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get a specific claim
    @Transactional(readOnly = true)
    public ExpenseClaimResponse getClaimById(
            Long claimId,
            Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        return mapToResponse(claim);
    }

    // Update a DRAFT claim
    @Transactional
    public ExpenseClaimResponse updateClaim(
            Long claimId,
            Long employeeId,
            ExpenseClaimRequest request) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new BusinessConflictException(
                    "Only DRAFT claims can be modified");
        }

        validateClaimItems(request);
        validateDuplicateItems(request.getItems());

        claim.setClaimDescription(request.getClaimDescription());
        claim.setClaimDate(request.getClaimDate());

        for (ClaimItem item : new ArrayList<>(claim.getItems())) {
            claim.removeItem(item);
        }

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (ExpenseClaimItemRequest itemRequest : request.getItems()) {

            ExpenseCategory category =
                    getActiveCategory(itemRequest.getCategoryId());

            ClaimItem item = new ClaimItem();

            item.setCategory(category);
            item.setDescription(itemRequest.getDescription());
            item.setAmount(itemRequest.getAmount());
            item.setExpenseDate(itemRequest.getExpenseDate());

            claim.addItem(item);

            totalAmount = totalAmount.add(itemRequest.getAmount());
        }

        if (totalAmount.compareTo(new BigDecimal("1000000.00")) > 0) {
            throw new IllegalArgumentException(
                    "Total claim amount cannot exceed 1000000");
        }

        claim.setClaimAmount(totalAmount);

        ExpenseClaim updatedClaim = expenseClaimRepository.save(claim);

        return mapToResponse(updatedClaim);
    }

    // Delete a DRAFT claim
    @Transactional
    public void deleteClaim(Long claimId, Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new BusinessConflictException(
                    "Only DRAFT claims can be deleted");
        }

        // Collect all receipt file paths before deleting the claim
        List<String> receiptPaths = claim.getReceipts()
                .stream()
                .map(receipt -> receipt.getFilePath())
                .toList();

        // Schedule physical file deletion after database commit
        claimReceiptService.deleteFilesAfterCommit(receiptPaths);

        // Cascade removes associated database records
        expenseClaimRepository.delete(claim);
    }

    // Submit a claim
    @Transactional
    public ExpenseClaimResponse submitClaim(
            Long claimId,
            Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new BusinessConflictException(
                    "Only DRAFT claims can be submitted");
        }

        if (claim.getItems() == null || claim.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one expense item is required");
        }

        if (claim.getClaimAmount() == null ||
                claim.getClaimAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Claim amount must be greater than zero");
        }

        boolean hasReceipt =
                claimReceiptRepository.existsByClaimClaimId(claimId);

        if (!hasReceipt) {
            throw new IllegalArgumentException(
                    "At least one receipt must be uploaded before submission");
        }

        claim.setStatus(ExpenseClaim.ClaimStatus.SUBMITTED);
        claim.setSubmittedAt(LocalDateTime.now());

        ExpenseClaim submittedClaim = expenseClaimRepository.save(claim);

        return mapToResponse(submittedClaim);
    }

    // Find claim by claim ID and employee ID
    public ExpenseClaim findEmployeeClaim(
            Long claimId,
            Long employeeId) {

        return expenseClaimRepository
                .findByClaimIdAndEmployeeId(claimId, employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense claim not found"));
    }

    // Validate expense category
    private ExpenseCategory getActiveCategory(Long categoryId) {

        ExpenseCategory category =
                expenseCategoryRepository.findById(categoryId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Expense category not found"));

        if (!category.isActive()) {
            throw new IllegalArgumentException(
                    "Selected expense category is inactive");
        }

        return category;
    }

    // Validate claim and its expense items
    private void validateClaimItems(ExpenseClaimRequest request) {

        if (request.getClaimDate() == null
                || request.getClaimDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Claim date is required and cannot be in the future");
        }

        List<ExpenseClaimItemRequest> items = request.getItems();

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one expense item is required");
        }

        for (ExpenseClaimItemRequest item : items) {

            if (item == null || item.getCategoryId() == null) {
                throw new IllegalArgumentException(
                        "Expense category is required");
            }

            if (item.getAmount() == null
                    || item.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Expense amount must be greater than zero");
            }

            if (item.getAmount().compareTo(new BigDecimal("500000.00")) > 0) {
                throw new IllegalArgumentException(
                        "Individual expense cannot exceed 500000");
            }

            if (item.getExpenseDate() == null
                    || item.getExpenseDate().isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "Expense date is required and cannot be in the future");
            }
        }
    }

    // Convert ExpenseClaim entity to response DTO
    private ExpenseClaimResponse mapToResponse(ExpenseClaim claim) {

        ExpenseClaimResponse response = new ExpenseClaimResponse();

        response.setClaimId(claim.getClaimId());
        response.setEmployeeId(claim.getEmployeeId());
        response.setClaimDescription(claim.getClaimDescription());
        response.setClaimDate(claim.getClaimDate());
        response.setClaimAmount(claim.getClaimAmount());
        response.setStatus(claim.getStatus());
        response.setSubmittedAt(claim.getSubmittedAt());
        response.setCreatedAt(claim.getCreatedAt());

        List<ExpenseClaimItemResponse> itemResponses = new ArrayList<>();

        for (ClaimItem item : claim.getItems()) {

            ExpenseClaimItemResponse itemResponse =
                    new ExpenseClaimItemResponse();

            itemResponse.setItemId(item.getItemId());
            itemResponse.setCategoryId(item.getCategory().getCategoryId());
            itemResponse.setCategoryName(
                    item.getCategory().getCategoryName());
            itemResponse.setDescription(item.getDescription());
            itemResponse.setAmount(item.getAmount());
            itemResponse.setExpenseDate(item.getExpenseDate());

            itemResponses.add(itemResponse);
        }

        response.setItems(itemResponses);

        return response;
    }

    // Validate duplicate expense items
    private void validateDuplicateItems(
            List<ExpenseClaimItemRequest> items) {

        Set<List<Object>> uniqueItems = new HashSet<>();

        for (ExpenseClaimItemRequest item : items) {

            String normalizedDescription =
                    item.getDescription() == null
                            ? ""
                            : item.getDescription()
                            .trim()
                            .toLowerCase(Locale.ROOT);

            List<Object> key = List.of(
                    item.getCategoryId(),
                    item.getExpenseDate(),
                    item.getAmount().stripTrailingZeros(),
                    normalizedDescription
            );

            if (!uniqueItems.add(key)) {
                throw new IllegalArgumentException(
                        "Duplicate expense items are not allowed");
            }
        }
    }
}


