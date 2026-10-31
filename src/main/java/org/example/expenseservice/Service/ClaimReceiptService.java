package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ClaimReceiptRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.example.expenseservice.entity.ClaimReceipt;
import org.example.expenseservice.entity.ExpenseClaim;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Value("${app.receipts.storage-dir:uploads/receipts}")
    private String storageDirectory;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final ExpenseClaimRepository expenseClaimRepository;
    private final ClaimReceiptRepository claimReceiptRepository;

    @Autowired
    public ClaimReceiptService(ExpenseClaimRepository expenseClaimRepository,
                               ClaimReceiptRepository claimReceiptRepository) {
        this.expenseClaimRepository = expenseClaimRepository;
        this.claimReceiptRepository = claimReceiptRepository;
    }

    @Transactional
    public ClaimReceiptResponse uploadReceipt(Long claimId, Long employeeId, MultipartFile file) {

        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);

        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new IllegalArgumentException("Receipts can only be uploaded to draft claims");
        }

        validateFile(file);

        String contentType = file.getContentType();
        String extension = getExtension(contentType);

        try {
            Path directory = Paths.get(storageDirectory).toAbsolutePath().normalize();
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

            ClaimReceipt savedReceipt = claimReceiptRepository.save(receipt);

            return mapToResponse(savedReceipt);

        } catch (IOException exception) {
            throw new IllegalStateException("Unable to store receipt file", exception);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds the 5MB limit");
        }
    }

    private String getExtension(String contentType) {
        if (contentType == null) {
            return "";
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
                throw new IllegalArgumentException("Unsupported file type: " + contentType);
        }
    }

    private ClaimReceiptResponse mapToResponse(ClaimReceipt receipt) {
        ClaimReceiptResponse response = new ClaimReceiptResponse();
        response.setReceiptId(receipt.getReceiptId());
        response.setClaimId(receipt.getClaim().getClaimId());
        response.setFilePath(receipt.getFilePath());
        response.setFileName(Paths.get(receipt.getFilePath())
                .getFileName().toString());
        return response;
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

    @Transactional(readOnly = true)
    public byte[] downloadReceipt(
            Long claimId, Long receiptId, Long employeeId) {
        findEmployeeClaim(claimId, employeeId);
        ClaimReceipt receipt = findReceipt(claimId, receiptId);
        Path filePath = resolveStoredPath(receipt.getFilePath());
        if (!Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("Receipt file does not exist");
        }
        try {
            return Files.readAllBytes(filePath);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read receipt file", exception);
        }
    }

    public void deleteReceipt(Long claimId, Long receiptId, Long employeeId) {
        ExpenseClaim claim = findEmployeeClaim(claimId, employeeId);
        if (claim.getStatus() != ExpenseClaim.ClaimStatus.DRAFT) {
            throw new IllegalArgumentException(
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

    private ExpenseClaim findEmployeeClaim(Long claimId, Long employeeId) {
        return expenseClaimRepository.findByClaimIdAndEmployeeId(claimId, employeeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Expense claim not found"));
    }

    private ClaimReceipt findReceipt(Long claimId, Long receiptId) {
        return claimReceiptRepository
                .findByReceiptIdAndClaimClaimId(receiptId, claimId)
                .orElseThrow(() -> new IllegalArgumentException("Receipt not found"));
    }

    private Path resolveStoredPath(String storedPath) {
        Path directory = Paths.get(storageDirectory).toAbsolutePath().normalize();
        Path path = Paths.get(storedPath).toAbsolutePath().normalize();
        if (!path.startsWith(directory)) {
            throw new IllegalArgumentException("Invalid receipt storage path");
        }
        return path;
    }
}
