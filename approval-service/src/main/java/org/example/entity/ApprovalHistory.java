package org.example.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "approval_history")
public class ApprovalHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Long historyId;

    @Column(name="claim_id", nullable = false)
    private Long claimId;

    @Column(name="manager_id", nullable = false)
    private Long managerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimApproval.Decision decision;

    @Column(length = 500)
    private String comments;

    @Column(name="action_at", nullable = false)
    private LocalDateTime actionAt=LocalDateTime.now();
    public ApprovalHistory(){

    }
}
