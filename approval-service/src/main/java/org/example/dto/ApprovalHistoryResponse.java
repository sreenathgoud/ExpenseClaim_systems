package org.example.dto;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "An immutable audit entry for a claim decision.")
public record ApprovalHistoryResponse(
        @Schema(description = "History entry ID", example = "1") Long historyId,
        @Schema(description = "Claim ID", example = "123") Long claimId,
        @Schema(description = "Manager who made the decision", example = "42") Long managerId,
        @Schema(description = "Recorded decision", allowableValues = {"APPROVED", "REJECTED"}) ClaimApproval.Decision decision,
        @Schema(description = "Comment or rejection reason", maxLength = 500) String comments,
        @Schema(description = "Time the decision was recorded", example = "2026-01-02T03:04:05") LocalDateTime actionAt) {
    public static ApprovalHistoryResponse from(ApprovalHistory history) {
        return new ApprovalHistoryResponse(history.getHistoryId(), history.getClaimId(), history.getManagerId(),
                history.getDecision(), history.getComments(), history.getActionAt());
    }
}
