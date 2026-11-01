
package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimApprovalService {

    private final ClaimApprovalRepository approvals;
    private final ApprovalHistoryRepository history;
    private final TransactionTemplate decisionTransaction;

    public ClaimApprovalService(
            ClaimApprovalRepository approvals,
            ApprovalHistoryRepository history,
            PlatformTransactionManager transactionManager) {

        this.approvals = approvals;
        this.history = history;

        this.decisionTransaction = new TransactionTemplate(transactionManager);
        this.decisionTransaction.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public DecisionResult recordDecision(
            Long claimId,
            Long managerId,
            ClaimApproval.Decision decision,
            String comments) {

        requirePositiveId(claimId, "claimId");
        requirePositiveId(managerId, "managerId");

        if (decision == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Decision is required");
        }

        String trimmedComments = comments == null ? null : comments.trim();

        if (trimmedComments != null && trimmedComments.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Comments must be 500 characters or fewer");
        }

        if (decision == ClaimApproval.Decision.REJECTED
                && (trimmedComments == null || trimmedComments.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A rejection reason is required");
        }

        try {
            return decisionTransaction.execute(status ->
                    recordDecisionInTransaction(
                            claimId, managerId, decision, trimmedComments));

        } catch (DataIntegrityViolationException ex) {
            if (isClaimIdUniqueConstraintViolation(ex)) {
                throw alreadyDecided(claimId, ex);
            }
            throw ex;
        }
    }

    private DecisionResult recordDecisionInTransaction(
            Long claimId,
            Long managerId,
            ClaimApproval.Decision decision,
            String comments) {

        LocalDateTime now = LocalDateTime.now();

        if (approvals.findByClaimId(claimId).isPresent()) {
            throw alreadyDecided(claimId);
        }

        ClaimApproval current = new ClaimApproval();
        current.setClaimId(claimId);
        current.setManagerId(managerId);
        current.setDecision(decision);
        current.setComments(comments);
        current.setDecidedAt(now);

        ClaimApproval saved = approvals.saveAndFlush(current);

        ApprovalHistory entry = new ApprovalHistory();
        entry.setClaimId(claimId);
        entry.setManagerId(managerId);
        entry.setDecision(decision);
        entry.setComments(comments);
        entry.setActionAt(now);

        history.save(entry);

        return new DecisionResult(saved, true);
    }

    @Transactional(readOnly = true)
    public ClaimApproval getCurrentApproval(Long claimId) {

        requirePositiveId(claimId, "claimId");

        return approvals.findByClaimId(claimId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No current approval exists for claim " + claimId));
    }

    @Transactional(readOnly = true)
    public List<ApprovalHistory> getApprovalHistory(Long claimId) {

        requirePositiveId(claimId, "claimId");

        return history.findByClaimIdOrderByActionAtAsc(claimId);
    }

    private static void requirePositiveId(Long id, String name) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    name + " must be a positive number");
        }
    }

    private static ResponseStatusException alreadyDecided(Long claimId) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A decision has already been recorded for claim " + claimId);
    }

    private static ResponseStatusException alreadyDecided(
            Long claimId, Throwable cause) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A decision has already been recorded for claim " + claimId,
                cause);
    }

    private static boolean isClaimIdUniqueConstraintViolation(Throwable error) {

        for (Throwable cause = error; cause != null; cause = cause.getCause()) {

            if (cause instanceof ConstraintViolationException violation) {

                String constraintName = violation.getConstraintName();

                if (isClaimIdConstraintName(constraintName)) {
                    return true;
                }

                if (constraintName != null
                        && constraintName.toLowerCase().contains("constraint_")
                        && isClaimApprovalsClaimIdViolation(cause)) {
                    return true;
                }
            }

            if (cause instanceof SQLException sqlException) {

                if (sqlException.getErrorCode() == 1062
                        && isClaimIdConstraintName(sqlException.getMessage())) {
                    return true;
                }

                if ("23505".equals(sqlException.getSQLState())
                        && isClaimApprovalsClaimIdViolation(cause)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isClaimApprovalsClaimIdViolation(Throwable error) {

        for (Throwable cause = error; cause != null; cause = cause.getCause()) {

            String message = cause.getMessage();

            if (message != null) {
                String normalized = message.toLowerCase();

                if (normalized.contains("claim_approvals")
                        && normalized.contains("claim_id")) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isClaimIdConstraintName(String candidate) {

        if (candidate == null) {
            return false;
        }

        String normalized = candidate
                .replace("`", "")
                .replace("\"", "")
                .trim()
                .toLowerCase();

        int separator = normalized.lastIndexOf('.');

        if (separator >= 0) {
            normalized = normalized.substring(separator + 1);
        }

        return normalized.equals("uk_claim_approvals_claim_id")
                || normalized.equals("claim_id");
    }

    public record DecisionResult(
            ClaimApproval approval,
            boolean created) {
    }
}
