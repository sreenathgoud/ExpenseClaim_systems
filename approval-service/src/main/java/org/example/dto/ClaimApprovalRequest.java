package org.example.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.entity.ClaimApproval;

public record ClaimApprovalRequest(
        @NotNull(message = "Decision is required") ClaimApproval.Decision decision,
        @Size(max = 500, message = "Comments must be 500 characters or fewer") String comments) { }
