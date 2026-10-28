package org.example.dto;

import org.example.entity.ClaimApproval;

import java.time.LocalDateTime;

public record ClaimApprovalResponse(Long approvalId, Long claimId, Long managerId, ClaimApproval.Decision decision,
                                    String comments, LocalDateTime decidedAt) {
    public static ClaimApprovalResponse from(ClaimApproval approval) {
        return new ClaimApprovalResponse(approval.getApprovalId(), approval.getClaimId(), approval.getManagerId(),
                approval.getDecision(), approval.getComments(), approval.getDecidedAt());
    }
}
