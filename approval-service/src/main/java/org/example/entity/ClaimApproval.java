package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "claim_approval")
public class ClaimApproval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "approval_id")
    private Long approvalId;

    @Column(name = "claim_id", nullable = false)
    private Long claimId;

    @Column(name = "manager_id", nullable = false)
    private Long managerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Decision decision;

    private String comments;

    private LocalDateTime decidedAt;

    public enum Decision {
        APPROVED,
        REJECTED
    }

    public ClaimApproval() {
    }
}
