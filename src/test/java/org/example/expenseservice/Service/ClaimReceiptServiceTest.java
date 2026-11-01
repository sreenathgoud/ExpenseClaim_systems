package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ClaimReceiptRepository;
import org.example.expenseservice.Repository.ExpenseClaimRepository;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.example.expenseservice.entity.ClaimReceipt;
import org.example.expenseservice.entity.ExpenseClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.example.expenseservice.dto.ClaimReceiptDownloadResponse;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.assertEquals;
@ExtendWith(MockitoExtension.class)
class ClaimReceiptServiceTest {

    private static final Long CLAIM_ID = 100L;
    private static final Long EMPLOYEE_ID = 42L;

    @Mock
    private ClaimReceiptRepository claimReceiptRepository;

    @Mock
    private ExpenseClaimRepository expenseClaimRepository;

    @InjectMocks
    private ClaimReceiptService claimReceiptService;

    @TempDir
    Path tempDir;

    private ExpenseClaim draftClaim;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                claimReceiptService,
                "storageDirectory",
                tempDir.resolve("receipts").toString());

        draftClaim = new ExpenseClaim();
        draftClaim.setClaimId(CLAIM_ID);
        draftClaim.setEmployeeId(EMPLOYEE_ID);
        draftClaim.setClaimDate(LocalDate.of(2026, 10, 29));
        draftClaim.setStatus(ExpenseClaim.ClaimStatus.DRAFT);
    }

    @Test
    void uploadReceiptShouldStoreValidPdfAndSaveReceipt() throws IOException {
        assertUploadSucceeds("application/pdf", "receipt.pdf", ".pdf");
    }

    @Test
    void uploadReceiptShouldStoreValidJpegAndSaveReceipt() throws IOException {
        assertUploadSucceeds("image/jpeg", "receipt.jpg", ".jpg");
    }

    @Test
    void uploadReceiptShouldStoreValidPngAndSaveReceipt() throws IOException {
        assertUploadSucceeds("image/png", "receipt.png", ".png");
    }

    @Test
    void uploadReceiptShouldRejectNullFile() {
        givenEmployeeOwnsDraftClaim();

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, null));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void uploadReceiptShouldRejectEmptyFile() {
        givenEmployeeOwnsDraftClaim();
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, emptyFile));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void uploadReceiptShouldRejectFileLargerThanFiveMegabytes() {
        givenEmployeeOwnsDraftClaim();
        MockMultipartFile oversizedFile = new MockMultipartFile(
                "file", "large.pdf", "application/pdf",
                new byte[5 * 1024 * 1024 + 1]);

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, oversizedFile));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void uploadReceiptShouldRejectUnsupportedFileType() {
        givenEmployeeOwnsDraftClaim();
        MockMultipartFile unsupportedFile = new MockMultipartFile(
                "file", "receipt.txt", "text/plain", new byte[]{1, 2, 3});

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, unsupportedFile));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void uploadReceiptShouldRejectClaimNotOwnedByEmployee() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());
        MockMultipartFile file = validFile("application/pdf", "receipt.pdf");

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, file));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void uploadReceiptShouldRejectClaimThatIsNotDraft() {
        ExpenseClaim submittedClaim = claimWithStatus(
                ExpenseClaim.ClaimStatus.SUBMITTED);
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(submittedClaim));
        MockMultipartFile file = validFile("application/pdf", "receipt.pdf");

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, file));

        verify(claimReceiptRepository, never()).save(any(ClaimReceipt.class));
        assertFalse(Files.exists(tempDir.resolve("receipts")));
    }

    @Test
    void getClaimReceiptsShouldReturnReceiptsForEmployeeClaim() {
        givenEmployeeOwnsDraftClaim();
        ClaimReceipt receipt = receipt(501L, draftClaim,
                tempDir.resolve("receipt.pdf").toString());
        when(claimReceiptRepository.findByClaimClaimId(CLAIM_ID))
                .thenReturn(List.of(receipt));

        List<ClaimReceiptResponse> responses =
                claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID);

        assertEquals(1, responses.size());
        assertEquals(501L, responses.get(0).getReceiptId());
        assertEquals(CLAIM_ID, responses.get(0).getClaimId());
        assertEquals("receipt.pdf", responses.get(0).getFileName());
        verify(expenseClaimRepository)
                .findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID);
        verify(claimReceiptRepository).findByClaimClaimId(CLAIM_ID);
    }

    @Test
    void getClaimReceiptsShouldReturnEmptyListWhenNoReceiptsExist() {
        givenEmployeeOwnsDraftClaim();
        when(claimReceiptRepository.findByClaimClaimId(CLAIM_ID))
                .thenReturn(List.of());

        List<ClaimReceiptResponse> responses =
                claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID);

        assertTrue(responses.isEmpty());
        verify(claimReceiptRepository).findByClaimClaimId(CLAIM_ID);
    }

    @Test
    void getClaimReceiptsShouldRejectClaimNotOwnedByEmployee() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
    }

    @Test
    void downloadReceiptShouldReturnExistingReceiptDetails() throws IOException {

        givenEmployeeOwnsDraftClaim();

        byte[] expected = new byte[]{1, 2, 3, 4};

        Path file = tempDir.resolve("receipts").resolve("download.pdf");

        Files.createDirectories(file.getParent());
        Files.write(file, expected);

        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.of(receipt(
                        501L, draftClaim, file.toString())));

        ClaimReceiptDownloadResponse actual =
                claimReceiptService.downloadReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID);

        assertArrayEquals(expected, actual.getFileContent());

        assertEquals("download.pdf", actual.getFileName());

        assertEquals("application/pdf", actual.getContentType());

        verify(expenseClaimRepository)
                .findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID);

        verify(claimReceiptRepository)
                .findByReceiptIdAndClaimClaimId(501L, CLAIM_ID);
    }

    @Test
    void downloadReceiptShouldRejectReceiptFromDifferentClaim() {
        givenEmployeeOwnsDraftClaim();
        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.downloadReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));
    }

    @Test
    void downloadReceiptShouldRejectClaimNotOwnedByEmployee() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.downloadReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
    }

    @Test
    void downloadReceiptShouldRejectMissingFile() {
        givenEmployeeOwnsDraftClaim();
        Path missingFile = tempDir.resolve("receipts").resolve("missing.pdf");
        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.of(receipt(
                        501L, draftClaim, missingFile.toString())));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> claimReceiptService.downloadReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        assertEquals("Receipt file does not exist", exception.getMessage());
    }

    @Test
    void deleteReceiptShouldDeleteFileAndDatabaseRecord() throws IOException {
        givenEmployeeOwnsDraftClaim();
        Path file = tempDir.resolve("receipts").resolve("delete.pdf");
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[]{1, 2, 3});
        ClaimReceipt receipt = receipt(501L, draftClaim, file.toString());
        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.of(receipt));

        claimReceiptService.deleteReceipt(CLAIM_ID, 501L, EMPLOYEE_ID);

        assertFalse(Files.exists(file));
        verify(claimReceiptRepository).delete(receipt);
        verify(claimReceiptRepository)
                .findByReceiptIdAndClaimClaimId(501L, CLAIM_ID);
        verify(expenseClaimRepository)
                .findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void deleteReceiptShouldRejectClaimNotOwnedByEmployee() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.deleteReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
    }

    @Test
    void deleteReceiptShouldRejectClaimThatIsNotDraft() {
        ExpenseClaim submittedClaim = claimWithStatus(
                ExpenseClaim.ClaimStatus.SUBMITTED);
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(submittedClaim));

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.deleteReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        verifyNoInteractions(claimReceiptRepository);
    }

    @Test
    void deleteReceiptShouldRejectReceiptFromDifferentClaim() {
        givenEmployeeOwnsDraftClaim();
        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> claimReceiptService.deleteReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        verify(claimReceiptRepository, never()).delete(any(ClaimReceipt.class));
    }

    @Test
    void deleteReceiptShouldNotDeleteDatabaseRecordWhenFileDeletionFails()
            throws IOException {
        givenEmployeeOwnsDraftClaim();
        Path receiptDirectory = tempDir.resolve("receipts");
        Files.createDirectories(receiptDirectory);
        Path nonEmptyDirectory = Files.createDirectory(
                receiptDirectory.resolve("receipt-dir"));
        Files.write(nonEmptyDirectory.resolve("child.txt"), new byte[]{1});
        ClaimReceipt receipt = receipt(
                501L, draftClaim, nonEmptyDirectory.toString());
        when(claimReceiptRepository.findByReceiptIdAndClaimClaimId(501L, CLAIM_ID))
                .thenReturn(Optional.of(receipt));

        assertThrows(IllegalStateException.class,
                () -> claimReceiptService.deleteReceipt(
                        CLAIM_ID, 501L, EMPLOYEE_ID));

        verify(claimReceiptRepository, never()).delete(any(ClaimReceipt.class));
        assertTrue(Files.exists(nonEmptyDirectory));
    }
    @Test
    void uploadReceiptShouldDeleteFileWhenDatabaseSaveFails() throws IOException {

        givenEmployeeOwnsDraftClaim();

        when(claimReceiptRepository.save(any(ClaimReceipt.class)))
                .thenThrow(new RuntimeException("Simulated database failure"));

        MockMultipartFile file = validFile(
                "application/pdf", "receipt.pdf");

        assertThrows(RuntimeException.class,
                () -> claimReceiptService.uploadReceipt(
                        CLAIM_ID, EMPLOYEE_ID, file));

        Path receiptDirectory = tempDir.resolve("receipts");

        assertTrue(Files.exists(receiptDirectory));

        try (java.util.stream.Stream<Path> files =
                     Files.list(receiptDirectory)) {

            assertEquals(0, files.count());
        }
    }
    @Test
    void uploadReceiptShouldDeleteFileAfterTransactionRollback()
            throws IOException {

        givenEmployeeOwnsDraftClaim();

        when(claimReceiptRepository.save(any(ClaimReceipt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSynchronizationManager.initSynchronization();

        try {
            MockMultipartFile file = validFile(
                    "application/pdf", "receipt.pdf");

            ClaimReceiptResponse response =
                    claimReceiptService.uploadReceipt(
                            CLAIM_ID, EMPLOYEE_ID, file);

            Path uploadedFile = Path.of(response.getFilePath());

            assertTrue(Files.exists(uploadedFile));

            List<TransactionSynchronization> synchronizations =
                    TransactionSynchronizationManager.getSynchronizations();

            assertEquals(1, synchronizations.size());

            for (TransactionSynchronization synchronization : synchronizations) {
                synchronization.afterCompletion(
                        TransactionSynchronization.STATUS_ROLLED_BACK);
            }

            assertFalse(Files.exists(uploadedFile));

        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
    @Test
    void uploadReceiptShouldKeepFileAfterTransactionCommit()
            throws IOException {

        givenEmployeeOwnsDraftClaim();

        when(claimReceiptRepository.save(any(ClaimReceipt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSynchronizationManager.initSynchronization();

        try {
            MockMultipartFile file = validFile(
                    "application/pdf", "receipt.pdf");

            ClaimReceiptResponse response =
                    claimReceiptService.uploadReceipt(
                            CLAIM_ID, EMPLOYEE_ID, file);

            Path uploadedFile = Path.of(response.getFilePath());

            assertTrue(Files.exists(uploadedFile));

            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager.getSynchronizations()) {

                synchronization.afterCompletion(
                        TransactionSynchronization.STATUS_COMMITTED);
            }

            assertTrue(Files.exists(uploadedFile));

        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
    @Test
    void deleteFilesAfterCommitShouldDeletePhysicalReceiptFile()
            throws IOException {

        Path receiptDirectory = tempDir.resolve("receipts");

        Files.createDirectories(receiptDirectory);

        Path receiptFile = receiptDirectory.resolve("receipt.pdf");

        Files.write(receiptFile, new byte[]{1, 2, 3, 4});

        TransactionSynchronizationManager.initSynchronization();

        TransactionSynchronizationManager.setActualTransactionActive(true);

        try {
            claimReceiptService.deleteFilesAfterCommit(
                    List.of(receiptFile.toString()));

            // Before commit, file must still exist.
            assertTrue(Files.exists(receiptFile));

            for (TransactionSynchronization synchronization :
                    TransactionSynchronizationManager.getSynchronizations()) {

                synchronization.afterCommit();
            }

            // After commit callback, file should be deleted.
            assertFalse(Files.exists(receiptFile));

        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
    private void assertUploadSucceeds(
            String contentType, String originalFileName, String expectedExtension)
            throws IOException {
        givenEmployeeOwnsDraftClaim();
        when(claimReceiptRepository.save(any(ClaimReceipt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile file = validFile(contentType, originalFileName);

        ClaimReceiptResponse response = claimReceiptService.uploadReceipt(
                CLAIM_ID, EMPLOYEE_ID, file);

        ArgumentCaptor<ClaimReceipt> receiptCaptor =
                ArgumentCaptor.forClass(ClaimReceipt.class);
        verify(claimReceiptRepository).save(receiptCaptor.capture());
        ClaimReceipt savedReceipt = receiptCaptor.getValue();
        assertEquals(draftClaim, savedReceipt.getClaim());
        assertTrue(savedReceipt.getFilePath().endsWith(expectedExtension));
        assertTrue(Files.exists(Path.of(savedReceipt.getFilePath())));
        assertEquals(CLAIM_ID, response.getClaimId());
        assertTrue(response.getFileName().endsWith(expectedExtension));
    }

    private void givenEmployeeOwnsDraftClaim() {
        when(expenseClaimRepository.findByClaimIdAndEmployeeId(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(Optional.of(draftClaim));
    }

    private static MockMultipartFile validFile(
            String contentType, String originalFileName) {
        byte[] content = switch (contentType) {
            case "application/pdf" -> new byte[]{37, 80, 68, 70, 45, 49, 46, 55};
            case "image/jpeg" -> new byte[]{
                    (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
                    0, 16, 74, 70, 73, 70, 0, 1, (byte) 0xFF, (byte) 0xD9};
            case "image/png" -> new byte[]{
                    (byte) 0x89, 80, 78, 71, 13, 10, 26, 10,
                    0, 0, 0, 0};
            default -> throw new IllegalArgumentException(
                    "Unsupported test file type: " + contentType);
        };
        return new MockMultipartFile(
                "file", originalFileName, contentType,
                content);
    }

    private ExpenseClaim claimWithStatus(ExpenseClaim.ClaimStatus status) {
        ExpenseClaim claim = new ExpenseClaim();
        claim.setClaimId(CLAIM_ID);
        claim.setEmployeeId(EMPLOYEE_ID);
        claim.setClaimDate(LocalDate.of(2026, 10, 29));
        claim.setStatus(status);
        return claim;
    }

    private static ClaimReceipt receipt(
            Long receiptId, ExpenseClaim claim, String filePath) {
        ClaimReceipt receipt = new ClaimReceipt();
        receipt.setReceiptId(receiptId);
        receipt.setClaim(claim);
        receipt.setFilePath(filePath);
        receipt.setUploadedAt(LocalDateTime.of(2026, 10, 29, 10, 30));
        return receipt;
    }
}
