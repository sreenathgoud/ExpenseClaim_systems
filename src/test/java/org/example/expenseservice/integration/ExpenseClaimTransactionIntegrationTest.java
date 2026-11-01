
package org.example.expenseservice.integration;

import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;

import org.example.expenseservice.entity.ExpenseCategory;
import org.example.expenseservice.entity.ExpenseClaim;
import org.example.expenseservice.entity.ClaimItem;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.example.expenseservice.Service.ExpenseClaimService;
import org.example.expenseservice.dto.ExpenseClaimRequest;
import org.example.expenseservice.dto.ExpenseClaimItemRequest;
import org.example.expenseservice.Exception.ResourceNotFoundException;
import static org.junit.jupiter.api.Assertions.assertEquals;
@SpringBootTest
@ActiveProfiles("test")
class ExpenseClaimTransactionIntegrationTest {

    @Autowired
    private ExpenseClaimRepository expenseClaimRepository;

    @Autowired
    private ExpenseCategoryRepository expenseCategoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private ExpenseClaimService expenseClaimService;

    @Test
    void shouldRollbackClaimUpdateWhenCategoryDoesNotExist() {

        // Create a valid category
        ExpenseCategory category = new ExpenseCategory();
        category.setCategoryName("Original Travel " + UUID.randomUUID());
        category.setDescription("Original category");
        category.setActive(true);

        ExpenseCategory savedCategory =
                expenseCategoryRepository.saveAndFlush(category);

        Long employeeId = System.currentTimeMillis();

        // Create an existing draft claim
        ExpenseClaim claim = new ExpenseClaim();
        claim.setEmployeeId(employeeId);
        claim.setClaimDescription("Original business travel");
        claim.setClaimDate(LocalDate.now().minusDays(1));
        claim.setClaimAmount(new BigDecimal("200.00"));
        claim.setStatus(ExpenseClaim.ClaimStatus.DRAFT);

        // Add existing expense item
        ClaimItem existingItem = new ClaimItem();
        existingItem.setCategory(savedCategory);
        existingItem.setDescription("Original taxi expense");
        existingItem.setAmount(new BigDecimal("200.00"));
        existingItem.setExpenseDate(LocalDate.now().minusDays(1));

        claim.addItem(existingItem);

        ExpenseClaim savedClaim =
                expenseClaimRepository.saveAndFlush(claim);

        Long claimId = savedClaim.getClaimId();

        // Prepare invalid update request
        ExpenseClaimItemRequest newItem =
                new ExpenseClaimItemRequest();

        newItem.setCategoryId(999999L);
        newItem.setDescription("New hotel expense");
        newItem.setAmount(new BigDecimal("50.00"));
        newItem.setExpenseDate(LocalDate.now().minusDays(1));

        ExpenseClaimRequest request = new ExpenseClaimRequest();

        request.setClaimDescription("Modified business travel");
        request.setClaimDate(LocalDate.now());
        request.setItems(List.of(newItem));

        // Updating must fail because category does not exist
        assertThrows(
                ResourceNotFoundException.class,
                () -> expenseClaimService.updateClaim(
                        claimId, employeeId, request)
        );

        // Retrieve the claim after the failed transaction
        var actualClaim =
                expenseClaimService.getClaimById(claimId, employeeId);

        // Verify original data remains unchanged
        assertEquals(
                "Original business travel",
                actualClaim.getClaimDescription());

        assertEquals(
                new BigDecimal("200.00"),
                actualClaim.getClaimAmount());

        assertEquals(1, actualClaim.getItems().size());

        assertEquals(
                "Original taxi expense",
                actualClaim.getItems().get(0).getDescription());
    }

    @Test
    void shouldRollbackClaimAndItemsWhenTransactionFails() {

        // Create a category in the H2 database
        ExpenseCategory category = new ExpenseCategory();

        category.setCategoryName(
                "Rollback Test " + UUID.randomUUID());

        category.setDescription("Transaction rollback test");
        category.setActive(true);

        ExpenseCategory savedCategory =
                expenseCategoryRepository.saveAndFlush(category);

        Long categoryId = savedCategory.getCategoryId();

        Long employeeId = System.currentTimeMillis();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        // Start an actual database transaction
        assertThrows(IllegalStateException.class, () -> {

            transactionTemplate.executeWithoutResult(status -> {

                ExpenseCategory managedCategory =
                        expenseCategoryRepository.findById(categoryId)
                                .orElseThrow();

                ExpenseClaim claim = new ExpenseClaim();

                claim.setEmployeeId(employeeId);
                claim.setClaimDescription(
                        "Rollback Integration Test");
                claim.setClaimDate(LocalDate.now());
                claim.setClaimAmount(new BigDecimal("500.00"));
                claim.setStatus(ExpenseClaim.ClaimStatus.DRAFT);

                ClaimItem item = new ClaimItem();

                item.setCategory(managedCategory);
                item.setDescription("Taxi expense");
                item.setAmount(new BigDecimal("500.00"));
                item.setExpenseDate(LocalDate.now());

                claim.addItem(item);

                // Force SQL execution
                ExpenseClaim savedClaim =
                        expenseClaimRepository.saveAndFlush(claim);

                assertNotNull(savedClaim.getClaimId());
                assertNotNull(item.getItemId());

                // Deliberately fail the transaction
                throw new IllegalStateException(
                        "Simulated failure to verify database rollback");
            });
        });

        // Verify that the claim was rolled back
        List<ExpenseClaim> claims =
                expenseClaimRepository
                        .findByEmployeeIdOrderByCreatedAtDesc(employeeId);

        assertTrue(
                claims.isEmpty(),
                "Claim should not exist after transaction rollback");
    }
}
