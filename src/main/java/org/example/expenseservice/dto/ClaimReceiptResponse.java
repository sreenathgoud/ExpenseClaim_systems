package org.example.expenseservice.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ClaimReceiptResponse {
    private Long receiptId;
    private Long claimId;
    private String fileName;
    private String contentType;
    private LocalDateTime uploadedAt;
}
