package org.example.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.service.ClaimApprovalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/claims/{claimId}/approval")
public class ClaimApprovalController {
    private final ClaimApprovalService service;

    public ClaimApprovalController(ClaimApprovalService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ClaimApprovalResponse> recordDecision(@PathVariable Long claimId,
            @Valid @RequestBody ClaimApprovalRequest request, Principal principal) {
        if (principal == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        final Long managerId;
        try { managerId = Long.valueOf(principal.getName()); }
        catch (RuntimeException ex) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated identity is not mapped to a manager", ex); }
        ClaimApprovalService.DecisionResult result = service.recordDecision(claimId, managerId, request.decision(), request.comments());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ClaimApprovalResponse.from(result.approval()));
    }

    @GetMapping
    public ClaimApprovalResponse getCurrentApproval(@PathVariable Long claimId) {
        return ClaimApprovalResponse.from(service.getCurrentApproval(claimId));
    }

    @GetMapping("/history")
    public List<ApprovalHistoryResponse> getApprovalHistory(@PathVariable Long claimId) {
        return service.getApprovalHistory(claimId).stream().map(ApprovalHistoryResponse::from).toList();
    }

    public record ClaimApprovalRequest(@NotNull ClaimApproval.Decision decision, @Size(max = 500) String comments) { }
    public record ClaimApprovalResponse(Long approvalId, Long claimId, Long managerId, ClaimApproval.Decision decision,
                                        String comments, LocalDateTime decidedAt) {
        static ClaimApprovalResponse from(ClaimApproval a) { return new ClaimApprovalResponse(a.getApprovalId(), a.getClaimId(), a.getManagerId(), a.getDecision(), a.getComments(), a.getDecidedAt()); }
    }
    public record ApprovalHistoryResponse(Long historyId, Long claimId, Long managerId, ClaimApproval.Decision decision,
                                          String comments, LocalDateTime actionAt) {
        static ApprovalHistoryResponse from(ApprovalHistory h) { return new ApprovalHistoryResponse(h.getHistoryId(), h.getClaimId(), h.getManagerId(), h.getDecision(), h.getComments(), h.getActionAt()); }
    }
}
