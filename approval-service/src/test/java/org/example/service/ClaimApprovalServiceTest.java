package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.junit.jupiter.api.BeforeEach;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimApprovalServiceTest {
    @Mock ClaimApprovalRepository approvals;
    @Mock ApprovalHistoryRepository history;
    @Mock PlatformTransactionManager transactionManager;
    private ClaimApprovalService service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        TransactionTemplate transactionTemplate=new TransactionTemplate(transactionManager);
        service = new ClaimApprovalService(approvals, history, transactionManager);
    }

    @Test void createsSuccessfulApprovalAndMatchingHistory() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenAnswer(inv -> { ClaimApproval a = inv.getArgument(0); a.setApprovalId(2L); return a; });
        var result = service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, "  Looks good  ");
        assertTrue(result.created());
        assertEquals(ClaimApproval.Decision.APPROVED, result.approval().getDecision());
        assertEquals("Looks good", result.approval().getComments());
        var entry = org.mockito.ArgumentCaptor.forClass(ApprovalHistory.class);
        verify(history).save(entry.capture());
        assertEquals(7L, entry.getValue().getClaimId());
        assertEquals(3L, entry.getValue().getManagerId());
        assertEquals(ClaimApproval.Decision.APPROVED, entry.getValue().getDecision());
        assertEquals("Looks good", entry.getValue().getComments());
        assertNotNull(entry.getValue().getActionAt());
    }

    @Test void rejectionRequiresReasonAndDoesNotWrite() {
        assertThrows(ResponseStatusException.class, () -> service.recordDecision(7L, 3L, ClaimApproval.Decision.REJECTED, " "));
        verifyNoInteractions(approvals, history);
    }

    @Test void createsSuccessfulRejection() {
        when(approvals.findByClaimId(8L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenAnswer(inv -> { ClaimApproval a = inv.getArgument(0); a.setApprovalId(3L); return a; });
        var result = service.recordDecision(8L, 4L, ClaimApproval.Decision.REJECTED, "Missing receipt");
        assertTrue(result.created());
        assertEquals(ClaimApproval.Decision.REJECTED, result.approval().getDecision());
        verify(history).save(argThat(h -> h.getClaimId().equals(8L)
                && h.getManagerId().equals(4L) && h.getDecision() == ClaimApproval.Decision.REJECTED));
    }

    @Test void secondDecisionConflictsWithoutChangingApprovalOrAddingHistory() {
        ClaimApproval existing = new ClaimApproval(); existing.setApprovalId(5L); existing.setClaimId(7L);
        existing.setManagerId(3L); existing.setDecision(ClaimApproval.Decision.APPROVED);
        existing.setComments("Original");
        when(approvals.findByClaimId(7L)).thenReturn(Optional.of(existing));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.recordDecision(7L, 4L, ClaimApproval.Decision.REJECTED, "Missing receipt"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(ClaimApproval.Decision.APPROVED, existing.getDecision());
        assertEquals(3L, existing.getManagerId());
        assertEquals("Original", existing.getComments());
        verify(approvals, never()).saveAndFlush(any());
        verifyNoInteractions(history);
    }

    @Test void rejectsConcurrentFirstSubmissionWhenClaimUniqueConstraintIsHit() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        var cause = new org.hibernate.exception.ConstraintViolationException("duplicate", null,
                "claim_approvals.uk_claim_approvals_claim_id");
        when(approvals.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate", cause));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, null));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(history);
    }

    @Test void unrelatedIntegrityFailureIsNotReportedAsDuplicate() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("other integrity issue"));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, null));
        verifyNoInteractions(history);
    }

    @Test void validatesPositiveClaimAndManagerIdsAndDecision() {
        assertBadRequest(() -> service.recordDecision(0L, 3L, ClaimApproval.Decision.APPROVED, null));
        assertBadRequest(() -> service.recordDecision(7L, -1L, ClaimApproval.Decision.APPROVED, null));
        assertBadRequest(() -> service.recordDecision(7L, 3L, null, null));
        verifyNoInteractions(approvals, history);
    }

    @Test void rejectsCommentsOver500CharactersAfterTrimming() {
        assertBadRequest(() -> service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED,
                " " + "x".repeat(501) + " "));
        verifyNoInteractions(approvals, history);
    }

    @Test void trimsCommentsBeforeStoring() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenAnswer(inv -> { ClaimApproval a = inv.getArgument(0); a.setApprovalId(2L); return a; });
        var result = service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, "  fine  ");
        assertEquals("fine", result.approval().getComments());
        verify(history).save(argThat(h -> "fine".equals(h.getComments())));
    }

    @Test void historyPersistenceFailurePropagatesAndRollsBackDecisionTransaction() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenAnswer(inv -> { ClaimApproval a = inv.getArgument(0); a.setApprovalId(2L); return a; });
        when(history.save(any())).thenThrow(new DataIntegrityViolationException("history write failed"));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, null));
        verify(approvals).saveAndFlush(any());
        verify(history).save(any());
        verify(transactionManager).rollback(any(TransactionStatus.class));
    }

    private static void assertBadRequest(org.junit.jupiter.api.function.Executable action) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, action);
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
