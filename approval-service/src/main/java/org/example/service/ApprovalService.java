package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Coordinates current approval state, the audit history, and post-commit notification. */
@Service
public class ApprovalService {
    private final ClaimApprovalRepository claimApprovalRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ApprovalService(ClaimApprovalRepository claimApprovalRepository,
                           ApprovalHistoryRepository approvalHistoryRespository,
                           ApplicationEventPublisher eventPublisher) {
        this.claimApprovalRepository = Objects.requireNonNull(claimApprovalRepository);
        this.approvalHistoryRepository = Objects.requireNonNull(approvalHistoryRespository);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
    }

    @Transactional
    public ClaimApproval approveClaim(Long claimId, Long managerId, String comments) {
        return recordDecision(claimId, managerId, ClaimApproval.Decision.APPROVED, comments);
    }

    @Transactional
    public ClaimApproval rejectClaim(Long claimId, Long managerId, String rejectionReason) {
        if (rejectionReason == null || rejectionReason.isBlank()) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        return recordDecision(claimId, managerId, ClaimApproval.Decision.REJECTED, rejectionReason);
    }

    @Transactional(readOnly = true)
    public ClaimApproval getCurrentApproval(Long claimId) {
        requirePositiveId(claimId, "claimId");
        return claimApprovalRepository.findByClaimId(claimId)
                .orElseThrow(() -> new ApprovalNotFoundException("No approval found for claim " + claimId));
    }

    @Transactional(readOnly = true)
    public List<ApprovalHistory> getApprovalHistory(Long claimId) {
        requirePositiveId(claimId, "claimId");
        return approvalHistoryRepository.findByClaimIdOrderByActionAtAsc(claimId);
    }

    private ClaimApproval recordDecision(Long claimId, Long managerId,
                                         ClaimApproval.Decision decision, String comments) {
        requirePositiveId(claimId, "claimId");
        requirePositiveId(managerId, "managerId");
        if (comments != null && comments.length() > 500) {
            throw new IllegalArgumentException("Comments must be 500 characters or fewer");
        }

        ClaimApproval current = claimApprovalRepository.findByClaimId(claimId).orElse(null);
        if (current != null && current.getDecision() == ClaimApproval.Decision.APPROVED) {
            throw new InvalidApprovalOperationException("An approved claim cannot receive another decision");
        }
        if (current != null && current.getDecision() == decision) {
            throw new InvalidApprovalOperationException("This decision has already been recorded for the claim");
        }

        LocalDateTime now = LocalDateTime.now();
        if (current == null) {
            current = new ClaimApproval();
            current.setClaimId(claimId);
        }
        current.setManagerId(managerId);
        current.setDecision(decision);
        current.setComments(comments);
        current.setDecidedAt(now);
        ClaimApproval saved = claimApprovalRepository.save(current);

        ApprovalHistory history = new ApprovalHistory();
        history.setClaimId(claimId);
        history.setManagerId(managerId);
        history.setDecision(decision);
        history.setComments(comments);
        history.setActionAt(now);
        approvalHistoryRepository.save(history);

        eventPublisher.publishEvent(new ApprovalDecisionRecorded(
                saved.getApprovalId(), claimId, managerId, decision, comments, now));
        return saved;
    }

    private static void requirePositiveId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(name + " must be a positive number");
        }
    }

    /** Handle with an AFTER_COMMIT listener that calls the Expense Service API. */
    public record ApprovalDecisionRecorded(Long approvalId, Long claimId, Long managerId,
                                           ClaimApproval.Decision decision, String comments,
                                           LocalDateTime decidedAt) { }

    public static class ApprovalNotFoundException extends RuntimeException {
        public ApprovalNotFoundException(String message) { super(message); }
    }

    public static class InvalidApprovalOperationException extends RuntimeException {
        public InvalidApprovalOperationException(String message) { super(message); }
    }
}
