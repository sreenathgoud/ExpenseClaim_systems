package org.example.service;

import org.example.entity.ClaimApproval;
import org.example.repository.ClaimApprovalRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class ClaimApprovalService {
    private final ClaimApprovalRepository claimApprovalRepository;

    public ClaimApprovalService(ClaimApprovalRepository claimApprovalRepository) {
        this.claimApprovalRepository = Objects.requireNonNull(claimApprovalRepository);
    }

    /** Creates the current approval row, or replaces a prior rejection after upstream eligibility checks. */
    @Transactional
    public ClaimApproval saveDecision(Long claimId, Long managerId,
                                      ClaimApproval.Decision decision, String comments) {
        requirePositiveId(claimId, "claimId");
        requirePositiveId(managerId, "managerId");
        if (decision == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision is required");
        }
        if (comments != null && comments.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comments must be 500 characters or fewer");
        }
        if (decision == ClaimApproval.Decision.REJECTED && (comments == null || comments.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required");
        }

        ClaimApproval current = claimApprovalRepository.findByClaimId(claimId).orElse(null);
        if (current != null && current.getDecision() == ClaimApproval.Decision.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An approved claim cannot receive another decision");
        }
        if (current != null && current.getDecision() == decision) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This decision is already current for the claim");
        }
        if (current == null) {
            current = new ClaimApproval();
            current.setClaimId(claimId);
        }

        current.setManagerId(managerId);
        current.setDecision(decision);
        current.setComments(comments);
        current.setDecidedAt(LocalDateTime.now());
        return claimApprovalRepository.save(current);
    }

    @Transactional(readOnly = true)
    public ClaimApproval getCurrentApproval(Long claimId) {
        requirePositiveId(claimId, "claimId");
        return claimApprovalRepository.findByClaimId(claimId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No current approval exists for claim " + claimId));
    }

    private static void requirePositiveId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " must be a positive number");
        }
    }
}
