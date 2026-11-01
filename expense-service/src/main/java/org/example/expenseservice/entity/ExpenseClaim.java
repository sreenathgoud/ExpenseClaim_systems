package org.example.expenseservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "expense_claims")
@Getter
@Setter
public class ExpenseClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "claim_id")
    private Long claimId;

    // Employee ID belongs to the User Service.
    // No cross-service JPA relationship.
    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "claim_description", columnDefinition = "TEXT")
    private String claimDescription;

    @Column(name = "claim_date", nullable = false)
    private LocalDate claimDate;

    @Column(name = "claim_amount", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal claimAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus status = ClaimStatus.DRAFT;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private LocalDateTime createdAt;

    // One claim can contain multiple expense items.
    @OneToMany(
            mappedBy = "claim",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ClaimItem> items = new ArrayList<>();

    // One claim can have multiple receipt attachments.
    @OneToMany(
            mappedBy = "claim",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ClaimReceipt> receipts = new ArrayList<>();

    public enum ClaimStatus {
        DRAFT,
        SUBMITTED,
        UNDER_REVIEW,
        APPROVED,
        REJECTED,
        FINANCE_VERIFICATION,
        PAYMENT_PROCESSING,
        REIMBURSED
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    // Keep both sides of the item relationship synchronized.
    public void addItem(ClaimItem item) {
        items.add(item);
        item.setClaim(this);
    }

    public void removeItem(ClaimItem item) {
        items.remove(item);
        item.setClaim(null);
    }

    // Keep both sides of the receipt relationship synchronized.
    public void addReceipt(ClaimReceipt receipt) {
        receipts.add(receipt);
        receipt.setClaim(this);
    }

    public void removeReceipt(ClaimReceipt receipt) {
        receipts.remove(receipt);
        receipt.setClaim(null);
    }
}
