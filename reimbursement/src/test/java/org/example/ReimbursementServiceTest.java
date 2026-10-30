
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

        when(reimbursementRepository.findById(1L))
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

        when(reimbursementRepository.findById(1L))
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
    void deleteReimbursementSuccessfully() {
        Reimbursement reimbursement = new Reimbursement();

        when(reimbursementRepository.findById(1L))
                .thenReturn(Optional.of(reimbursement));

        reimbursementService.deleteReimbursement(1L);

        verify(reimbursementRepository).delete(reimbursement);
    }
}

