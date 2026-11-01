package org.example.dto;

import org.example.entity.ClaimApproval;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "The current decision recorded for a claim.")
public record ClaimApprovalResponse(
        @Schema(description = "Approval record ID", example = "1") Long approvalId,
        @Schema(description = "Claim ID", example = "123") Long claimId,
        @Schema(description = "Manager who recorded the decision", example = "42") Long managerId,
        @Schema(description = "The claim decision", allowableValues = {"APPROVED", "REJECTED"}) ClaimApproval.Decision decision,
        @Schema(description = "Stored comment or rejection reason", maxLength = 500) String comments,
        @Schema(description = "Decision timestamp", example = "2026-01-02T03:04:05") LocalDateTime decidedAt) {
    public static ClaimApprovalResponse from(ClaimApproval approval) {
        return new ClaimApprovalResponse(approval.getApprovalId(), approval.getClaimId(), approval.getManagerId(),
                approval.getDecision(), approval.getComments(), approval.getDecidedAt());
    }
}
