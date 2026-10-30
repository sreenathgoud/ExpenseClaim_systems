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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
