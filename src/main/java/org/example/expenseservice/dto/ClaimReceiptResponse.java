package org.example.expenseservice.dto;



import lombok.Data;

@Data // This automatically generates setFilePath(), setReceiptId(), etc.
public class ClaimReceiptResponse {
    private Long receiptId;
    private Long claimId;
    private String filePath;
    private String fileName;
}
