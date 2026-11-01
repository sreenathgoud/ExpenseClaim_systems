package org.example.expenseservice.controller;

import org.example.expenseservice.Service.ClaimReceiptService;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.example.expenseservice.dto.ClaimReceiptDownloadResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

        ClaimReceiptDownloadResponse download =
                claimReceiptService.downloadReceipt(
                        claimId, receiptId, employeeId);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(download.getFileName())
                                .build()
                                .toString()
                )
                .contentType(
                        MediaType.parseMediaType(download.getContentType())
                )
                .contentLength(download.getFileContent().length)
                .body(download.getFileContent());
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
