package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ClaimReceiptRepository;
import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.dto.ExpenseClaimItemRequest;
import org.example.expenseservice.dto.ExpenseClaimRequest;
import org.example.expenseservice.dto.ExpenseClaimResponse;
import org.example.expenseservice.entity.ClaimItem;
import org.example.expenseservice.entity.ExpenseCategory;
import org.example.expenseservice.entity.ExpenseClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseClaimServiceTest {

    private static final Long EMPLOYEE_ID = 42L;
    private static final Long CLAIM_ID = 100L;

    @Mock
    private ExpenseClaimRepository expenseClaimRepository;

    @Mock
    private ExpenseCategoryRepository expenseCategoryRepository;

    @Mock
    private ClaimReceiptRepository claimReceiptRepository;

    @InjectMocks
    private ExpenseClaimService expenseClaimService;

    private ExpenseCategory travelCategory;
    private ExpenseCategory mealsCategory;

    @BeforeEach
    void setUp() {
        travelCategory = category(1L, "Travel", true);
        mealsCategory = category(2L, "Meals", true);
    }

    @Test
    void createClaimShouldSaveClaimWithMultipleItemsAndCorrectTotal() {
        ExpenseClaimRequest request = request(
                item(1L, "Taxi", "25.50"),
                item(2L, "Lunch", "14.50"));
        when(expenseCategoryRepository.findById(1L))
                .thenReturn(Optional.of(travelCategory));
        when(expenseCategoryRepository.findById(2L))
                .thenReturn(Optional.of(mealsCategory));
        when(expenseClaimRepository.save(any(ExpenseClaim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClaimResponse response =
                expenseClaimService.createClaim(EMPLOYEE_ID, request);

        ArgumentCaptor<ExpenseClaim> claimCaptor =
                ArgumentCaptor.forClass(ExpenseClaim.class);
        verify(expenseClaimRepository).save(claimCaptor.capture());
        ExpenseClaim savedClaim = claimCaptor.getValue();
        assertEquals(EMPLOYEE_ID, savedClaim.getEmployeeId());
        assertEquals(ExpenseClaim.ClaimStatus.DRAFT, savedClaim.getStatus());
        assertEquals(new BigDecimal("40.00"), savedClaim.getClaimAmount());
        assertEquals(2, savedClaim.getItems().size());
        assertEquals(savedClaim, savedClaim.getItems().get(0).getClaim());
        assertEquals(new BigDecimal("40.00"), response.getClaimAmount());
        assertEquals(2, response.getItems().size());
        assertEquals(ExpenseClaim.ClaimStatus.DRAFT, response.getStatus());
        verify(expenseCategoryRepository).findById(1L);
        verify(expenseCategoryRepository).findById(2L);
    }

    @Test
    void createClaimShouldRejectInactiveCategory() {
        ExpenseCategory inactiveCategory = category(1L, "Travel", false);
        when(expenseCategoryRepository.findById(1L))
                .thenReturn(Optional.of(inactiveCategory));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.createClaim(
                        EMPLOYEE_ID, request(item(1L, "Taxi", "10.00"))));

        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void createClaimShouldRejectMissingCategory() {
        when(expenseCategoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.createClaim(
                        EMPLOYEE_ID, request(item(99L, "Taxi", "10.00"))));

        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void getEmployeeClaimsShouldReturnEmployeeClaims() {
        ExpenseClaim claim = claim(1L, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "20.00");
        claim.addItem(claimItem(travelCategory, "Taxi", "20.00"));
        when(expenseClaimRepository.findByEmployeeIdOrderByCreatedAtDesc(EMPLOYEE_ID))
                .thenReturn(List.of(claim));

        List<ExpenseClaimResponse> responses =
                expenseClaimService.getEmployeeClaims(EMPLOYEE_ID);

        assertEquals(1, responses.size());
        assertEquals(1L, responses.get(0).getClaimId());
        assertEquals(EMPLOYEE_ID, responses.get(0).getEmployeeId());
        assertEquals("Travel", responses.get(0).getItems().get(0).getCategoryName());
        verify(expenseClaimRepository)
                .findByEmployeeIdOrderByCreatedAtDesc(EMPLOYEE_ID);
    }

    @Test
    void managerClaimsAreLimitedToTheAssignedEmployeeIds() {
        ExpenseClaim claim = claim(
                CLAIM_ID, EMPLOYEE_ID, ExpenseClaim.ClaimStatus.SUBMITTED, "25.50");
        when(expenseClaimRepository.findByEmployeeIdInOrderByCreatedAtDesc(
                List.of(EMPLOYEE_ID)))
                .thenReturn(List.of(claim));

        List<ExpenseClaimResponse> result =
                expenseClaimService.getClaimsForManager(List.of(EMPLOYEE_ID));

        assertEquals(List.of(CLAIM_ID),
                result.stream().map(ExpenseClaimResponse::getClaimId).toList());
        verify(expenseClaimRepository)
                .findByEmployeeIdInOrderByCreatedAtDesc(List.of(EMPLOYEE_ID));
    }

    @Test
    void managerCannotRetrieveAClaimOutsideTheAssignedEmployeeIds() {
        ExpenseClaim claim = claim(
                CLAIM_ID, 999L, ExpenseClaim.ClaimStatus.SUBMITTED, "25.50");
        when(expenseClaimRepository.findById(CLAIM_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> expenseClaimService.getClaimForManager(
                        CLAIM_ID, List.of(EMPLOYEE_ID)));
    }

    @Test
    void getEmployeeClaimsShouldReturnEmptyListWhenEmployeeHasNoClaims() {
        when(expenseClaimRepository.findByEmployeeIdOrderByCreatedAtDesc(EMPLOYEE_ID))
                .thenReturn(List.of());

        List<ExpenseClaimResponse> responses =
                expenseClaimService.getEmployeeClaims(EMPLOYEE_ID);

        assertTrue(responses.isEmpty());
        verify(expenseClaimRepository)
                .findByEmployeeIdOrderByCreatedAtDesc(EMPLOYEE_ID);
    }

    @Test
    void getClaimByIdShouldReturnClaimForEmployee() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "20.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        ExpenseClaimResponse response =
                expenseClaimService.getClaimById(CLAIM_ID, EMPLOYEE_ID);

        assertEquals(CLAIM_ID, response.getClaimId());
        assertEquals(EMPLOYEE_ID, response.getEmployeeId());
        verify(expenseClaimRepository).findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void getClaimByIdShouldThrowWhenClaimDoesNotBelongToEmployeeOrDoesNotExist() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.getClaimById(CLAIM_ID, EMPLOYEE_ID));
    }

    @Test
    void updateClaimShouldUpdateDraftAndRecalculateTotal() {
        ExpenseClaim existingClaim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "99.00");
        existingClaim.addItem(claimItem(travelCategory, "Old item", "99.00"));
        ExpenseClaimRequest request = request(
                item(1L, "Taxi", "12.00"),
                item(2L, "Lunch", "8.50"));
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(existingClaim));
        when(expenseCategoryRepository.findById(1L))
                .thenReturn(Optional.of(travelCategory));
        when(expenseCategoryRepository.findById(2L))
                .thenReturn(Optional.of(mealsCategory));
        when(expenseClaimRepository.save(any(ExpenseClaim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClaimResponse response = expenseClaimService.updateClaim(
                CLAIM_ID, EMPLOYEE_ID, request);

        assertEquals("Updated claim", existingClaim.getClaimDescription());
        assertEquals(new BigDecimal("20.50"), existingClaim.getClaimAmount());
        assertEquals(2, existingClaim.getItems().size());
        assertEquals(new BigDecimal("20.50"), response.getClaimAmount());
        assertEquals(2, response.getItems().size());
        verify(expenseClaimRepository).save(existingClaim);
    }

    @Test
    void updateClaimShouldRejectNonDraftClaim() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.SUBMITTED, "10.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.updateClaim(
                        CLAIM_ID, EMPLOYEE_ID, request(item(1L, "Taxi", "10.00"))));

        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
        verifyNoInteractions(expenseCategoryRepository);
    }

    @Test
    void updateClaimShouldRejectInactiveCategory() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "0.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));
        when(expenseCategoryRepository.findById(1L))
                .thenReturn(Optional.of(category(1L, "Travel", false)));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.updateClaim(
                        CLAIM_ID, EMPLOYEE_ID, request(item(1L, "Taxi", "10.00"))));

        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void updateClaimShouldRejectMissingCategory() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "0.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));
        when(expenseCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.updateClaim(
                        CLAIM_ID, EMPLOYEE_ID, request(item(99L, "Taxi", "10.00"))));

        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void deleteClaimShouldDeleteDraftClaim() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "10.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        expenseClaimService.deleteClaim(CLAIM_ID, EMPLOYEE_ID);

        verify(expenseClaimRepository).delete(claim);
    }

    @Test
    void deleteClaimShouldRejectNonDraftClaimWithoutDeleting() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.SUBMITTED, "10.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.deleteClaim(CLAIM_ID, EMPLOYEE_ID));

        verify(expenseClaimRepository, never()).delete(any(ExpenseClaim.class));
    }

    @Test
    void submitClaimShouldSubmitDraftWithReceipt() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "25.00");
        claim.addItem(claimItem(travelCategory, "Taxi", "25.00"));
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));
        when(claimReceiptRepository.existsByClaimClaimId(CLAIM_ID)).thenReturn(true);
        when(expenseClaimRepository.save(any(ExpenseClaim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseClaimResponse response =
                expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID);

        assertEquals(ExpenseClaim.ClaimStatus.SUBMITTED, claim.getStatus());
        assertEquals(ExpenseClaim.ClaimStatus.SUBMITTED, response.getStatus());
        assertNotNull(claim.getSubmittedAt());
        assertEquals(claim.getSubmittedAt(), response.getSubmittedAt());
        verify(claimReceiptRepository).existsByClaimClaimId(CLAIM_ID);
        verify(expenseClaimRepository).save(claim);
    }

    @Test
    void submitClaimShouldRejectNonDraftClaim() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.SUBMITTED, "25.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void submitClaimShouldRejectClaimWithoutItems() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "25.00");
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    @Test
    void submitClaimShouldRejectZeroAmount() {
        assertSubmitRejectsAmount("0.00");
    }

    @Test
    void submitClaimShouldRejectNegativeAmount() {
        assertSubmitRejectsAmount("-1.00");
    }

    @Test
    void submitClaimShouldRejectClaimWithoutReceipt() {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, "25.00");
        claim.addItem(claimItem(travelCategory, "Taxi", "25.00"));
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));
        when(claimReceiptRepository.existsByClaimClaimId(CLAIM_ID)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID));

        verify(claimReceiptRepository).existsByClaimClaimId(CLAIM_ID);
        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
        assertEquals(ExpenseClaim.ClaimStatus.DRAFT, claim.getStatus());
    }

    private void assertSubmitRejectsAmount(String amount) {
        ExpenseClaim claim = claim(CLAIM_ID, EMPLOYEE_ID,
                ExpenseClaim.ClaimStatus.DRAFT, amount);
        claim.addItem(claimItem(travelCategory, "Taxi", amount));
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
                () -> expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
        verify(expenseClaimRepository, never()).save(any(ExpenseClaim.class));
    }

    private static ExpenseClaimRequest request(ExpenseClaimItemRequest... items) {
        ExpenseClaimRequest request = new ExpenseClaimRequest();
        request.setClaimDescription("Updated claim");
        request.setClaimDate(LocalDate.of(2026, 10, 30));
        request.setItems(List.of(items));
        return request;
    }

    private static ExpenseClaimItemRequest item(
            Long categoryId, String description, String amount) {
        ExpenseClaimItemRequest item = new ExpenseClaimItemRequest();
        item.setCategoryId(categoryId);
        item.setDescription(description);
        item.setAmount(new BigDecimal(amount));
        item.setExpenseDate(LocalDate.of(2026, 10, 29));
        return item;
    }

    private static ExpenseClaim claim(
            Long claimId, Long employeeId,
            ExpenseClaim.ClaimStatus status, String amount) {
        ExpenseClaim claim = new ExpenseClaim();
        claim.setClaimId(claimId);
        claim.setEmployeeId(employeeId);
        claim.setClaimDescription("Original claim");
        claim.setClaimDate(LocalDate.of(2026, 10, 28));
        claim.setClaimAmount(new BigDecimal(amount));
        claim.setStatus(status);
        return claim;
    }

    private static ClaimItem claimItem(
            ExpenseCategory category, String description, String amount) {
        ClaimItem item = new ClaimItem();
        item.setCategory(category);
        item.setDescription(description);
        item.setAmount(new BigDecimal(amount));
        item.setExpenseDate(LocalDate.of(2026, 10, 29));
        return item;
    }

    private static ExpenseCategory category(Long id, String name, boolean active) {
        ExpenseCategory category = new ExpenseCategory();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setActive(active);
        return category;
    }
}
