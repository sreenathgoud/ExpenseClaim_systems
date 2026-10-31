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
