package org.example.dto;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;

import java.time.LocalDateTime;

public record ApprovalHistoryResponse(Long historyId, Long claimId, Long managerId, ClaimApproval.Decision decision,
                                      String comments, LocalDateTime actionAt) {
    public static ApprovalHistoryResponse from(ApprovalHistory history) {
        return new ApprovalHistoryResponse(history.getHistoryId(), history.getClaimId(), history.getManagerId(),
                history.getDecision(), history.getComments(), history.getActionAt());
    }
}
