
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

        when(reimbursementRepository.save(any(Reimbursement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reimbursement result =
                reimbursementService.createReimbursement(request);

        assertEquals(10L, result.getClaimId());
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

        assertThrows(IllegalArgumentException.class,
                () -> reimbursementService.createReimbursement(request));

        verify(reimbursementRepository, never()).save(any());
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
