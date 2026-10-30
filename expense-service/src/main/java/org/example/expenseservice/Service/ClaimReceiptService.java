package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ClaimReceiptRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.example.expenseservice.entity.ClaimReceipt;
import org.example.expenseservice.entity.ExpenseClaim;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class ClaimReceiptService {

    private final ClaimReceiptRepository claimReceiptRepository;
    private final ExpenseClaimRepository expenseClaimRepository;

    @Value("${app.receipts.storage-dir:uploads/receipts}")
    private String storageDirectory;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    public ClaimReceiptService(
            ClaimReceiptRepository claimReceiptRepository,
            ExpenseClaimRepository expenseClaimRepository) {
        this.claimReceiptRepository = claimReceiptRepository;
        this.expenseClaimRepository = expenseClaimRepository;
    }

    @Transactional
    public ClaimReceiptResponse uploadReceipt(
            Long claimId, Long employeeId, MultipartFile file) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new IllegalArgumentException(
                    "Receipts can only be uploaded to draft claims");
        }

        validateFile(file);

        String contentType = file.getContentType();
        String extension = getExtension(contentType);

        try {
            Path directory = Paths.get(storageDirectory)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            String fileName = UUID.randomUUID() + extension;
            Path filePath = directory.resolve(fileName).normalize();

            if (!filePath.startsWith(directory)) {
                throw new IllegalArgumentException("Invalid file path");
            }

            file.transferTo(filePath);

            ClaimReceipt receipt = new ClaimReceipt();
            receipt.setClaim(claim);
            receipt.setFilePath(filePath.toString());

            ClaimReceipt savedReceipt =
                    claimReceiptRepository.save(receipt);

            return mapToResponse(savedReceipt);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to store receipt file", exception);
        }
    }

    @Transactional(readOnly = true)
    public List<ClaimReceiptResponse> getClaimReceipts(
            Long claimId, Long employeeId) {

        findEmployeeClaim(claimId, employeeId);

        return claimReceiptRepository.findByClaimClaimId(claimId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private ExpenseClaim findEmployeeClaim(
            Long claimId, Long employeeId) {

        return expenseClaimRepository
                .findByClaimIdAndEmployeeId(claimId, employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Expense claim not found"));
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Receipt file is required");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Receipt file cannot exceed 5 MB");
        }

        String contentType = file.getContentType();

        if (!"application/pdf".equals(contentType)
                && !"image/jpeg".equals(contentType)
                && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Only PDF, JPEG and PNG files are allowed");
        }
    }

    private String getExtension(String contentType) {

        return switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            default -> throw new IllegalArgumentException(
                    "Unsupported receipt file type");
        };
    }

    private ClaimReceiptResponse mapToResponse(ClaimReceipt receipt) {

        ClaimReceiptResponse response = new ClaimReceiptResponse();

        response.setReceiptId(receipt.getReceiptId());
        response.setClaimId(receipt.getClaim().getClaimId());
        response.setFileName(
                Paths.get(receipt.getFilePath()).getFileName().toString());
        response.setContentType(
                getContentType(receipt.getFilePath()));
        response.setUploadedAt(receipt.getUploadedAt());

        return response;
    }

    private String getContentType(String filePath) {
        try {
            return Files.probeContentType(Paths.get(filePath));
        } catch (IOException exception) {
            return null;
        }
    }
    @Transactional(readOnly = true)
    public byte[] downloadReceipt(
            Long claimId, Long receiptId, Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        ClaimReceipt receipt = claimReceiptRepository
                .findByReceiptIdAndClaimClaimId(receiptId, claimId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Receipt not found"));

        try {
            Path filePath = Paths.get(receipt.getFilePath())
                    .toAbsolutePath()
                    .normalize();

            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                throw new IllegalArgumentException(
                        "Receipt file does not exist");
            }

            return Files.readAllBytes(filePath);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read receipt file", exception);
        }
    }
    @Transactional
    public void deleteReceipt(
            Long claimId, Long receiptId, Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new IllegalArgumentException(
                    "Receipts can only be deleted from draft claims");
        }

        ClaimReceipt receipt = claimReceiptRepository
                .findByReceiptIdAndClaimClaimId(receiptId, claimId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Receipt not found"));

        Path filePath = Paths.get(receipt.getFilePath())
                .toAbsolutePath()
                .normalize();

        try {
            Files.deleteIfExists(filePath);
            claimReceiptRepository.delete(receipt);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to delete receipt file", exception);
        }
    }
}

