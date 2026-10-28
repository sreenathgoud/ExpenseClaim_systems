package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimApprovalServiceTest {
    @Mock ClaimApprovalRepository approvals;
    @Mock ApprovalHistoryRepository history;
    @InjectMocks ClaimApprovalService service;

    @Test void createsDecisionAndHistory() {
        when(approvals.findByClaimId(7L)).thenReturn(Optional.empty());
        when(approvals.saveAndFlush(any())).thenAnswer(inv -> { ClaimApproval a = inv.getArgument(0); a.setApprovalId(2L); return a; });
        var result = service.recordDecision(7L, 3L, ClaimApproval.Decision.APPROVED, "Looks good");
        assertTrue(result.created());
        assertEquals(ClaimApproval.Decision.APPROVED, result.approval().getDecision());
        verify(history).save(any(ApprovalHistory.class));
    }

    @Test void rejectionRequiresReasonAndDoesNotWrite() {
        assertThrows(ResponseStatusException.class, () -> service.recordDecision(7L, 3L, ClaimApproval.Decision.REJECTED, " "));
        verifyNoInteractions(approvals, history);
    }

    @Test void updatesCurrentAndAppendsHistory() {
        ClaimApproval existing = new ClaimApproval(); existing.setApprovalId(5L); existing.setClaimId(7L);
        when(approvals.findByClaimId(7L)).thenReturn(Optional.of(existing));
        when(approvals.saveAndFlush(existing)).thenReturn(existing);
        var result = service.recordDecision(7L, 4L, ClaimApproval.Decision.REJECTED, "Missing receipt");
        assertFalse(result.created());
        verify(approvals).saveAndFlush(existing);
        verify(history).save(any(ApprovalHistory.class));
    }
}
