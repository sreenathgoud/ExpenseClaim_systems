package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "claim_approvals", uniqueConstraints = @UniqueConstraint(name = "uk_claim_approvals_claim_id", columnNames = "claim_id"))
public class ClaimApproval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "approval_id")
    private Long approvalId;

    @Column(name = "claim_id", nullable = false, unique = true)
    private Long claimId;

    @Column(name = "manager_id", nullable = false)
    private Long managerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Decision decision;

    @Column(length = 500)
    private String comments;

    @Column(name = "decided_at", nullable = false)
    private LocalDateTime decidedAt;

    public enum Decision {
        APPROVED,
        REJECTED
    }

    public ClaimApproval() {
    }
}
