
package org.example;

import org.example.dto.ReimbursementRequestDTO;
import org.example.entity.FinanceStatus;
import org.example.entity.Reimbursement;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.ReimbursementRepository;
import org.example.service.ReimbursementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReimbursementServiceTest {

    @Mock
    private ReimbursementRepository reimbursementRepository;

    @InjectMocks
    private ReimbursementService reimbursementService;

    @Test
    void createReimbursementSuccessfully() {
        ReimbursementRequestDTO request = new ReimbursementRequestDTO();
        request.setClaimId(10L);
        request.setEmployeeId(101L);

        when(reimbursementRepository.save(any(Reimbursement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reimbursement result =
                reimbursementService.createReimbursement(request);

        assertEquals(10L, result.getClaimId());
        assertEquals(101L, result.getEmployeeId());
        verify(reimbursementRepository).save(any(Reimbursement.class));
    }

    @Test
    void createReimbursementWithNullRequest() {
        assertThrows(IllegalArgumentException.class,
                () -> reimbursementService.createReimbursement(null));

        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void createReimbursementWithInvalidClaimId() {
        ReimbursementRequestDTO request = new ReimbursementRequestDTO();
        request.setClaimId(0L);
        request.setEmployeeId(101L);

        assertThrows(IllegalArgumentException.class,
                () -> reimbursementService.createReimbursement(request));

        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void createReimbursementRequiresEmployeeId() {
        ReimbursementRequestDTO request = new ReimbursementRequestDTO();
        request.setClaimId(10L);

        assertThrows(IllegalArgumentException.class,
                () -> reimbursementService.createReimbursement(request));

        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void createsLegacyReimbursementOwnerOnRepeatRequest() {
        Reimbursement existing = new Reimbursement();
        existing.setClaimId(10L);
        when(reimbursementRepository.findByClaimId(10L))
                .thenReturn(Optional.of(existing));
        when(reimbursementRepository.save(existing)).thenReturn(existing);

        ReimbursementRequestDTO request = new ReimbursementRequestDTO();
        request.setClaimId(10L);
        request.setEmployeeId(101L);

        Reimbursement result = reimbursementService.createReimbursement(request);

        assertSame(existing, result);
        assertEquals(101L, result.getEmployeeId());
        verify(reimbursementRepository).save(existing);
    }

    @Test
    void getAllReimbursementsSuccessfully() {
        Reimbursement first = new Reimbursement();
        Reimbursement second = new Reimbursement();

        when(reimbursementRepository.findAll())
                .thenReturn(Arrays.asList(first, second));

        List<Reimbursement> result =
                reimbursementService.getAllReimbursements();

        assertEquals(2, result.size());
        verify(reimbursementRepository).findAll();
    }

    @Test
    void getReimbursementByIdSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();

        when(reimbursementRepository.findById(1L))
                .thenReturn(Optional.of(reimbursement));

        Reimbursement result =
                reimbursementService.getReimbursementById(1L);

        assertNotNull(result);
        assertSame(reimbursement, result);
    }

    @Test
    void getReimbursementByInvalidId() {
        when(reimbursementRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> reimbursementService.getReimbursementById(999L));
    }

    @Test
    void getReimbursementByClaimIdSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setClaimId(10L);
        when(reimbursementRepository.findByClaimId(10L))
                .thenReturn(Optional.of(reimbursement));

        assertSame(reimbursement, reimbursementService.getReimbursementByClaimId(10L));
    }

    @Test
    void getReimbursementByMissingClaimIdReturnsNotFound() {
        when(reimbursementRepository.findByClaimId(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> reimbursementService.getReimbursementByClaimId(999L));
    }

    @Test
    void assignsEmployeeOwnerToLegacyReimbursement() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(12L);
        when(reimbursementRepository.findById(12L))
                .thenReturn(Optional.of(reimbursement));
        when(reimbursementRepository.save(reimbursement)).thenReturn(reimbursement);

        Reimbursement result =
                reimbursementService.assignEmployeeOwnerIfMissing(12L, 101L);

        assertSame(reimbursement, result);
        assertEquals(101L, result.getEmployeeId());
        verify(reimbursementRepository).save(reimbursement);
    }

    @Test
    void doesNotReassignLegacyReimbursementToAnotherEmployee() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(12L);
        reimbursement.setEmployeeId(101L);
        when(reimbursementRepository.findById(12L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(ResourceNotFoundException.class,
                () -> reimbursementService.assignEmployeeOwnerIfMissing(12L, 202L));

        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void verifyReimbursementSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        when(reimbursementRepository.save(any(Reimbursement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reimbursement result =
                reimbursementService.verifyReimbursement(
                        1L, 100L, new BigDecimal("5000.00"));

        assertEquals(100L, result.getVerifiedBy());
        assertEquals(new BigDecimal("5000.00"), result.getApprovedAmount());
        assertEquals(FinanceStatus.VERIFIED, result.getFinanceStatus());
    }

    @Test
    void rejectReimbursementSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        when(reimbursementRepository.save(any(Reimbursement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reimbursement result =
                reimbursementService.rejectReimbursement(
                        1L, "Invalid expense receipt");

        assertEquals(FinanceStatus.REJECTED, result.getFinanceStatus());
        assertEquals("Invalid expense receipt",
                result.getRejectionReason());
    }

    @Test
    void rejectReimbursementWithNullReasonDoesNotModifyOrSave() {
        assertInvalidRejectionReasonDoesNotModifyOrSave(null);
    }

    @Test
    void rejectReimbursementWithEmptyReasonDoesNotModifyOrSave() {
        assertInvalidRejectionReasonDoesNotModifyOrSave("");
    }

    @Test
    void rejectReimbursementWithWhitespaceReasonDoesNotModifyOrSave() {
        assertInvalidRejectionReasonDoesNotModifyOrSave(" \t \n ");
    }

    private void assertInvalidRejectionReasonDoesNotModifyOrSave(String reason) {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setFinanceStatus(FinanceStatus.PENDING);
        reimbursement.setVerifiedBy(123L);
        reimbursement.setApprovedAmount(new BigDecimal("125.00"));
        reimbursement.setRejectionReason("Existing value");

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(IllegalArgumentException.class,
                () -> reimbursementService.rejectReimbursement(1L, reason));

        assertEquals(FinanceStatus.PENDING, reimbursement.getFinanceStatus());
        assertEquals(123L, reimbursement.getVerifiedBy());
        assertEquals(new BigDecimal("125.00"), reimbursement.getApprovedAmount());
        assertEquals("Existing value", reimbursement.getRejectionReason());
        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void verifyAlreadyVerifiedReimbursementIsRejectedWithoutSaving() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setFinanceStatus(FinanceStatus.VERIFIED);
        reimbursement.setVerifiedBy(200L);
        reimbursement.setApprovedAmount(new BigDecimal("450.00"));

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(IllegalStateException.class,
                () -> reimbursementService.verifyReimbursement(
                        1L, 300L, new BigDecimal("500.00")));

        assertEquals(FinanceStatus.VERIFIED, reimbursement.getFinanceStatus());
        assertEquals(200L, reimbursement.getVerifiedBy());
        assertEquals(new BigDecimal("450.00"), reimbursement.getApprovedAmount());
        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void rejectAlreadyVerifiedReimbursementIsRejectedWithoutSaving() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setFinanceStatus(FinanceStatus.VERIFIED);
        reimbursement.setVerifiedBy(200L);
        reimbursement.setApprovedAmount(new BigDecimal("450.00"));

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(IllegalStateException.class,
                () -> reimbursementService.rejectReimbursement(1L, "Duplicate decision"));

        assertEquals(FinanceStatus.VERIFIED, reimbursement.getFinanceStatus());
        assertEquals(200L, reimbursement.getVerifiedBy());
        assertEquals(new BigDecimal("450.00"), reimbursement.getApprovedAmount());
        assertNull(reimbursement.getRejectionReason());
        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void verifyAlreadyRejectedReimbursementIsRejectedWithoutSaving() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setFinanceStatus(FinanceStatus.REJECTED);
        reimbursement.setRejectionReason("Original rejection");

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(IllegalStateException.class,
                () -> reimbursementService.verifyReimbursement(
                        1L, 300L, new BigDecimal("500.00")));

        assertEquals(FinanceStatus.REJECTED, reimbursement.getFinanceStatus());
        assertEquals("Original rejection", reimbursement.getRejectionReason());
        assertNull(reimbursement.getVerifiedBy());
        assertNull(reimbursement.getApprovedAmount());
        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void rejectAlreadyRejectedReimbursementIsRejectedWithoutSaving() {
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setFinanceStatus(FinanceStatus.REJECTED);
        reimbursement.setRejectionReason("Original rejection");

        when(reimbursementRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(reimbursement));

        assertThrows(IllegalStateException.class,
                () -> reimbursementService.rejectReimbursement(1L, "New rejection"));

        assertEquals(FinanceStatus.REJECTED, reimbursement.getFinanceStatus());
        assertEquals("Original rejection", reimbursement.getRejectionReason());
        assertNull(reimbursement.getVerifiedBy());
        assertNull(reimbursement.getApprovedAmount());
        verify(reimbursementRepository, never()).save(any());
    }

    @Test
    void deleteReimbursementSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();

        when(reimbursementRepository.findById(1L))
                .thenReturn(Optional.of(reimbursement));

        reimbursementService.deleteReimbursement(1L);

        verify(reimbursementRepository).delete(reimbursement);
    }
}
