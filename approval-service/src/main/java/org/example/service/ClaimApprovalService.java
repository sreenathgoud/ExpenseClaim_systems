package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimApprovalService {
    private final ClaimApprovalRepository approvals;
    private final ApprovalHistoryRepository history;

    public ClaimApprovalService(ClaimApprovalRepository approvals, ApprovalHistoryRepository history) {
        this.approvals = approvals;
        this.history = history;
    }

    @Transactional
    public DecisionResult recordDecision(Long claimId, Long managerId, ClaimApproval.Decision decision, String comments) {
        requirePositiveId(claimId, "claimId");
        requirePositiveId(managerId, "managerId");
        if (decision == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision is required");
        if (comments != null && comments.length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comments must be 500 characters or fewer");
        if (decision == ClaimApproval.Decision.REJECTED && (comments == null || comments.isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required");

        LocalDateTime now = LocalDateTime.now();
        ClaimApproval current = approvals.findByClaimId(claimId).orElseGet(ClaimApproval::new);
        boolean created = current.getApprovalId() == null;
        current.setClaimId(claimId);
        current.setManagerId(managerId);
        current.setDecision(decision);
        current.setComments(comments == null ? null : comments.trim());
        current.setDecidedAt(now);
        try {
            ClaimApproval saved = approvals.saveAndFlush(current);
            ApprovalHistory entry = new ApprovalHistory();
            entry.setClaimId(claimId);
            entry.setManagerId(managerId);
            entry.setDecision(decision);
            entry.setComments(current.getComments());
            entry.setActionAt(now);
            history.save(entry);
            return new DecisionResult(saved, created);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A current approval already exists for this claim", ex);
        }
    }

    @Transactional(readOnly = true)
    public ClaimApproval getCurrentApproval(Long claimId) {
        requirePositiveId(claimId, "claimId");
        return approvals.findByClaimId(claimId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No current approval exists for claim " + claimId));
    }

    @Transactional(readOnly = true)
    public List<ApprovalHistory> getApprovalHistory(Long claimId) {
        requirePositiveId(claimId, "claimId");
        return history.findByClaimIdOrderByActionAtAsc(claimId);
    }

    private static void requirePositiveId(Long id, String name) {
        if (id == null || id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " must be a positive number");
    }

    public record DecisionResult(ClaimApproval approval, boolean created) { }
}
