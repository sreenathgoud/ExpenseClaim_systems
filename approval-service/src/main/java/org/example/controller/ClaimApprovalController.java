package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.ApprovalHistoryResponse;
import org.example.dto.ClaimApprovalRequest;
import org.example.dto.ClaimApprovalResponse;
import org.example.service.ClaimApprovalService;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/claims/{claimId}/approval")
@OpenAPIDefinition(info = @Info(title = "Expense Claim Approval Service API", version = "1.0",
        description = "APIs for recording and retrieving claim approval decisions."))
@Tag(name = "Claim Approvals", description = "Record and inspect a claim's single approval decision")
public class ClaimApprovalController {
    private final ClaimApprovalService service;

    public ClaimApprovalController(ClaimApprovalService service) { this.service = service; }

    @Operation(summary = "Record a claim decision", description = "Records the claim's only decision. The manager ID " +
            "is taken from the current request principal, not from request data. A claim can have exactly one " +
            "APPROVED or REJECTED decision from one manager; any subsequent decision returns HTTP 409. " +
            "REJECTED decisions require a nonblank reason.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Decision recorded", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ClaimApprovalResponse.class), examples = @ExampleObject(value = "{\"approvalId\":1,\"claimId\":123,\"managerId\":42,\"decision\":\"APPROVED\",\"comments\":\"Approved for reimbursement\",\"decidedAt\":\"2026-01-02T03:04:05\"}"))),
            @ApiResponse(responseCode = "200", description = "Decision recorded", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ClaimApprovalResponse.class), examples = @ExampleObject(value = "{\"approvalId\":1,\"claimId\":123,\"managerId\":42,\"decision\":\"APPROVED\",\"comments\":\"Approved for reimbursement\",\"decidedAt\":\"2026-01-02T03:04:05\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid claim ID or request fields", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"comments Comments must be 500 characters or fewer\",\"instance\":\"/api/claims/123/approval\",\"errors\":{\"comments\":[\"Comments must be 500 characters or fewer\"]}}"))),
            @ApiResponse(responseCode = "401", description = "No usable authenticated manager identity was supplied", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "A decision has already been recorded for this claim", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Conflict\",\"status\":409,\"detail\":\"A decision has already been recorded for claim 123\",\"instance\":\"/api/claims/123/approval\"}"))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"An unexpected error occurred.\",\"instance\":\"/api/claims/123/approval\"}")))
    })
    @PostMapping
    public ResponseEntity<ClaimApprovalResponse> recordDecision(@PathVariable Long claimId,
            @Parameter(description = "Positive ID of the claim", required = true, example = "123") @Valid
            @RequestBody(description = "Decision and optional comment", required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ClaimApprovalRequest.class),
                            examples = @ExampleObject(name = "Approval decision", value = "{\"decision\":\"APPROVED\",\"comments\":\"Approved for reimbursement\"}")))
            @org.springframework.web.bind.annotation.RequestBody ClaimApprovalRequest request, Principal principal) {
        if (principal == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        final Long managerId;
        try { managerId = Long.valueOf(principal.getName()); }
        catch (RuntimeException ex) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated identity is not mapped to a manager", ex); }
        ClaimApprovalService.DecisionResult result = service.recordDecision(claimId, managerId, request.decision(), request.comments());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ClaimApprovalResponse.from(result.approval()));
    }

    @Operation(summary = "Get the current claim decision", description = "Returns the one recorded decision for this claim.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current decision", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ClaimApprovalResponse.class), examples = @ExampleObject(value = "{\"approvalId\":1,\"claimId\":123,\"managerId\":42,\"decision\":\"APPROVED\",\"comments\":\"Approved for reimbursement\",\"decidedAt\":\"2026-01-02T03:04:05\"}"))),
            @ApiResponse(responseCode = "400", description = "Claim ID is not positive", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No decision has been recorded for this claim", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"No current approval exists for claim 123\",\"instance\":\"/api/claims/123/approval\"}"))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"An unexpected error occurred.\",\"instance\":\"/api/claims/123/approval\"}")))
    })
    @GetMapping
    public ClaimApprovalResponse getCurrentApproval(
            @Parameter(description = "Positive ID of the claim", required = true, example = "123")
            @PathVariable Long claimId) {
        return ClaimApprovalResponse.from(service.getCurrentApproval(claimId));
    }

    @Operation(summary = "Get decision history", description = "Returns the audit history for the claim in action-time order.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Decision history", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = ApprovalHistoryResponse.class)), examples = @ExampleObject(value = "[{\"historyId\":1,\"claimId\":123,\"managerId\":42,\"decision\":\"APPROVED\",\"comments\":\"Approved for reimbursement\",\"actionAt\":\"2026-01-02T03:04:05\"}]"))),
            @ApiResponse(responseCode = "400", description = "Claim ID is not positive", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(value = "{\"type\":\"about:blank\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"An unexpected error occurred.\",\"instance\":\"/api/claims/123/approval/history\"}")))
    })
    @GetMapping("/history")
    public List<ApprovalHistoryResponse> getApprovalHistory(
            @Parameter(description = "Positive ID of the claim", required = true, example = "123")
            @PathVariable Long claimId) {
        return service.getApprovalHistory(claimId).stream().map(ApprovalHistoryResponse::from).toList();
    }
}
