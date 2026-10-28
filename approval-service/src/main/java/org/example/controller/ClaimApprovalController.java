package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.ApprovalHistoryResponse;
import org.example.dto.ClaimApprovalRequest;
import org.example.dto.ClaimApprovalResponse;
import org.example.service.ClaimApprovalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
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
}
