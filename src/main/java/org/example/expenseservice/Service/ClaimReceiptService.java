
package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ClaimReceiptRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.example.expenseservice.dto.ClaimReceiptDownloadResponse;
import org.example.expenseservice.entity.ClaimReceipt;
import org.example.expenseservice.entity.ExpenseClaim;
import org.example.expenseservice.Exception.ResourceNotFoundException;
import org.example.expenseservice.Exception.BusinessConflictException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ClaimReceiptService {

    private static final Logger log =
            LoggerFactory.getLogger(ClaimReceiptService.class);

    @Value("${app.receipts.storage-dir:uploads/receipts}")
    private String storageDirectory;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final ExpenseClaimRepository expenseClaimRepository;
    private final ClaimReceiptRepository claimReceiptRepository;

    public ClaimReceiptService(
            ExpenseClaimRepository expenseClaimRepository,
            ClaimReceiptRepository claimReceiptRepository) {

        this.expenseClaimRepository = expenseClaimRepository;
        this.claimReceiptRepository = claimReceiptRepository;
    }

    // Upload receipt
    @Transactional
    public ClaimReceiptResponse uploadReceipt(
            Long claimId,
            Long employeeId,
            MultipartFile file) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new BusinessConflictException(
                    "Receipts can only be uploaded to draft claims");
        }

        validateFile(file);

        String contentType = file.getContentType();
        String extension = getExtension(contentType);

        Path filePath = null;

        try {
            Path directory = Paths.get(storageDirectory)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directory);

            String fileName = UUID.randomUUID() + extension;

            filePath = directory.resolve(fileName).normalize();

            if (!filePath.startsWith(directory)) {
                throw new IllegalArgumentException("Invalid file path");
            }

            // Store the physical file
            file.transferTo(filePath);

            // Keep a reference for transaction completion callback
            Path uploadedFilePath = filePath;

            // Delete physical file if database transaction rolls back
            if (TransactionSynchronizationManager.isSynchronizationActive()) {

                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCompletion(int status) {

                                if (status != STATUS_COMMITTED) {
                                    try {
                                        Files.deleteIfExists(uploadedFilePath);

                                    } catch (IOException | SecurityException exception) {
                                        log.error(
                                                "Failed to clean up receipt after transaction rollback: {}",
                                                uploadedFilePath,
                                                exception);
                                    }
                                }
                            }
                        }
                );
            }

            ClaimReceipt receipt = new ClaimReceipt();
            receipt.setClaim(claim);
            receipt.setFilePath(filePath.toString());

            ClaimReceipt savedReceipt =
                    claimReceiptRepository.save(receipt);

            return mapToResponse(savedReceipt);

        } catch (IOException exception) {

            IllegalStateException failure =
                    new IllegalStateException(
                            "Unable to store receipt file", exception);

            deleteUploadedFile(filePath, failure);

            throw failure;

        } catch (RuntimeException exception) {

            deleteUploadedFile(filePath, exception);

            throw exception;
        }
    }

    // Validate uploaded file
    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file cannot be empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size exceeds the 5MB limit");
        }
    }

    // Delete uploaded file if an upload operation fails
    private void deleteUploadedFile(
            Path filePath,
            RuntimeException originalException) {

        if (filePath == null) {
            return;
        }

        try {
            Files.deleteIfExists(filePath);

        } catch (IOException | SecurityException cleanupException) {

            originalException.addSuppressed(cleanupException);

            log.error(
                    "Failed to delete uploaded receipt file: {}",
                    filePath,
                    cleanupException);
        }
    }

    // Get extension from content type
    private String getExtension(String contentType) {

        if (contentType == null) {
            throw new IllegalArgumentException(
                    "Unsupported file type");
        }

        switch (contentType) {
            case "image/jpeg":
            case "image/jpg":
                return ".jpg";

            case "image/png":
                return ".png";

            case "application/pdf":
                return ".pdf";

            default:
                throw new IllegalArgumentException(
                        "Unsupported file type: " + contentType);
        }
    }

    // Convert receipt entity to response DTO
    private ClaimReceiptResponse mapToResponse(ClaimReceipt receipt) {

        ClaimReceiptResponse response = new ClaimReceiptResponse();

        response.setReceiptId(receipt.getReceiptId());
        response.setClaimId(receipt.getClaim().getClaimId());
        response.setFilePath(receipt.getFilePath());

        response.setFileName(
                Paths.get(receipt.getFilePath())
                        .getFileName()
                        .toString());

        return response;
    }

    // Get all receipts belonging to a claim
    @Transactional(readOnly = true)
    public List<ClaimReceiptResponse> getClaimReceipts(
            Long claimId,
            Long employeeId) {

        findEmployeeClaim(claimId, employeeId);

        return claimReceiptRepository.findByClaimClaimId(claimId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Download receipt
    @Transactional(readOnly = true)
    public ClaimReceiptDownloadResponse downloadReceipt(
            Long claimId,
            Long receiptId,
            Long employeeId) {

        findEmployeeClaim(claimId, employeeId);

        ClaimReceipt receipt = findReceipt(claimId, receiptId);

        Path filePath = resolveStoredPath(receipt.getFilePath());

        if (!Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException(
                    "Receipt file does not exist");
        }

        try {
            byte[] fileContent = Files.readAllBytes(filePath);

            String fileName = filePath.getFileName().toString();

            String contentType = determineContentType(fileName);

            return new ClaimReceiptDownloadResponse(
                    fileContent,
                    fileName,
                    contentType
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read receipt file", exception);
        }
    }

    // Determine download content type
    private String determineContentType(String fileName) {

        String name = fileName.toLowerCase(Locale.ROOT);

        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }

        if (name.endsWith(".png")) {
            return "image/png";
        }

        if (name.endsWith(".pdf")) {
            return "application/pdf";
        }

        return "application/octet-stream";
    }

    // Delete an individual receipt from a DRAFT claim
    public void deleteReceipt(
            Long claimId,
            Long receiptId,
            Long employeeId) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new BusinessConflictException(
                    "Receipts can only be deleted from draft claims");
        }

        ClaimReceipt receipt = findReceipt(claimId, receiptId);

        Path filePath = resolveStoredPath(receipt.getFilePath());

        byte[] fileContents = null;

        try {
            if (Files.exists(filePath)) {
                fileContents = Files.readAllBytes(filePath);
                Files.delete(filePath);
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to delete receipt file", exception);
        }

        try {
            claimReceiptRepository.delete(receipt);

        } catch (RuntimeException exception) {

            if (fileContents != null) {
                try {
                    Files.write(filePath, fileContents);

                } catch (IOException restoreException) {
                    exception.addSuppressed(restoreException);
                }
            }

            throw exception;
        }
    }

    // Find claim using claim ID and employee ID
    private ExpenseClaim findEmployeeClaim(
            Long claimId,
            Long employeeId) {

        return expenseClaimRepository
                .findByClaimIdAndEmployeeId(claimId, employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense claim not found"));
    }

    // Find receipt belonging to a particular claim
    private ClaimReceipt findReceipt(
            Long claimId,
            Long receiptId) {

        return claimReceiptRepository
                .findByReceiptIdAndClaimClaimId(receiptId, claimId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Receipt not found"));
    }

    // Validate stored file path
    private Path resolveStoredPath(String storedPath) {

        Path directory = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize();

        Path path = Paths.get(storedPath)
                .toAbsolutePath()
                .normalize();

        if (!path.startsWith(directory)) {
            throw new IllegalArgumentException(
                    "Invalid receipt storage path");
        }

        return path;
    }

    // Delete receipt files only after successful claim deletion
    public void deleteFilesAfterCommit(List<String> storedPaths) {

        if (storedPaths == null || storedPaths.isEmpty()) {
            return;
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()
                || !TransactionSynchronizationManager.isActualTransactionActive()) {

            throw new IllegalStateException(
                    "Receipt cleanup must be registered inside an active transaction");
        }

        List<Path> filePaths = new ArrayList<>();

        for (String storedPath : storedPaths) {

            if (storedPath != null && !storedPath.isBlank()) {
                filePaths.add(resolveStoredPath(storedPath));
            }
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        for (Path filePath : filePaths) {

                            try {
                                Files.deleteIfExists(filePath);

                            } catch (IOException | SecurityException exception) {

                                log.error(
                                        "Unable to delete receipt file after claim deletion: {}",
                                        filePath,
                                        exception);
                            }
                        }
                    }
                }
        );
    }
}
