package org.example.expenseservice.dto;


import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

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