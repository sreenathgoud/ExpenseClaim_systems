package org.example.controller;

import org.example.entity.ClaimApproval;
import org.example.service.ClaimApprovalService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/claims/{claimId}/approval")
public class ClaimApprovalController {
    private final ClaimApprovalService claimApprovalService;

    public ClaimApprovalController(ClaimApprovalService claimApprovalService) {
        this.claimApprovalService = claimApprovalService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimApprovalResponse recordDecision(@PathVariable Long claimId,
                                                @RequestBody DecisionRequest request) {
        ClaimApproval approval = claimApprovalService.saveDecision(
                claimId, request.managerId(), request.decision(), request.comments());
        return ClaimApprovalResponse.from(approval);
    }

    @GetMapping
    public ClaimApprovalResponse getCurrentApproval(@PathVariable Long claimId) {
        return ClaimApprovalResponse.from(claimApprovalService.getCurrentApproval(claimId));
    }

    public record DecisionRequest(Long managerId, ClaimApproval.Decision decision, String comments) { }

    public record ClaimApprovalResponse(Long approvalId, Long claimId, Long managerId,
                                        ClaimApproval.Decision decision, String comments,
                                        LocalDateTime decidedAt) {
        private static ClaimApprovalResponse from(ClaimApproval approval) {
            return new ClaimApprovalResponse(approval.getApprovalId(), approval.getClaimId(),
                    approval.getManagerId(), approval.getDecision(), approval.getComments(), approval.getDecidedAt());
        }
    }
}
