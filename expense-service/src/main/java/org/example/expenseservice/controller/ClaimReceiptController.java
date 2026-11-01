package org.example.expenseservice.controller;

import org.example.expenseservice.Service.ClaimReceiptService;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/expense-claims/{claimId}/receipts")
public class ClaimReceiptController {

    private final ClaimReceiptService claimReceiptService;

    public ClaimReceiptController(
            ClaimReceiptService claimReceiptService) {
        this.claimReceiptService = claimReceiptService;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<ClaimReceiptResponse> uploadReceipt(
            @PathVariable Long claimId,
            @RequestParam Long employeeId,
            @RequestParam("file") MultipartFile file) {

        ClaimReceiptResponse response =
                claimReceiptService.uploadReceipt(
                        claimId, employeeId, file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<ClaimReceiptResponse>> getClaimReceipts(
            @PathVariable Long claimId,
            @RequestParam Long employeeId) {

        List<ClaimReceiptResponse> receipts =
                claimReceiptService.getClaimReceipts(
                        claimId, employeeId);

        return ResponseEntity.ok(receipts);
    }
    @GetMapping("/{receiptId}/download")
    public ResponseEntity<byte[]> downloadReceipt(
            @PathVariable Long claimId,
            @PathVariable Long receiptId,
            @RequestParam Long employeeId) {

        byte[] fileContent = claimReceiptService.downloadReceipt(
                claimId, receiptId, employeeId);

        return ResponseEntity.ok()
                .header(
                        org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"receipt-" + receiptId + "\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                .body(fileContent);
    }

    @DeleteMapping("/{receiptId}")
    public ResponseEntity<Void> deleteReceipt(
            @PathVariable Long claimId,
            @PathVariable Long receiptId,
            @RequestParam Long employeeId) {

        claimReceiptService.deleteReceipt(
                claimId, receiptId, employeeId);

        return ResponseEntity.noContent().build();
    }

}
