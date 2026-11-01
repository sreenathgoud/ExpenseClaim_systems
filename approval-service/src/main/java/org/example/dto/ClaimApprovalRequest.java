package org.example.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.entity.ClaimApproval;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A claim decision. Only one decision can be recorded per claim; a second submission returns HTTP 409.")
public record ClaimApprovalRequest(
        @Schema(description = "Decision to record. REJECTED requires a nonblank reason in comments.",
                requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"APPROVED", "REJECTED"})
        @NotNull(message = "Decision is required") ClaimApproval.Decision decision,
        @Schema(description = "Optional comment or rejection reason; at most 500 characters.", maxLength = 500,
                example = "Receipt is missing")
        @Size(max = 500, message = "Comments must be 500 characters or fewer") String comments) { }
