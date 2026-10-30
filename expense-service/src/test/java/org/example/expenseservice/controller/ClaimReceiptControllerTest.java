package org.example.expenseservice.controller;

import jakarta.servlet.ServletException;
import org.example.expenseservice.Service.ClaimReceiptService;
import org.example.expenseservice.dto.ClaimReceiptResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClaimReceiptController.class)
class ClaimReceiptControllerTest {

    private static final Long CLAIM_ID = 100L;
    private static final Long EMPLOYEE_ID = 42L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClaimReceiptService claimReceiptService;

    @Test
    void uploadPdfReceiptShouldReturnCreatedAndPassRequestToService()
            throws Exception {
        assertUploadSucceeds("application/pdf", "receipt.pdf");
    }

    @Test
    void uploadJpegReceiptShouldReturnCreatedAndPassRequestToService()
            throws Exception {
        assertUploadSucceeds("image/jpeg", "receipt.jpg");
    }

    @Test
    void uploadPngReceiptShouldReturnCreatedAndPassRequestToService()
            throws Exception {
        assertUploadSucceeds("image/png", "receipt.png");
    }

    @Test
    void uploadReceiptShouldReturnBadRequestForIllegalArgumentException()
            throws Exception {
        MockMultipartFile file = multipartFile("application/pdf", "receipt.pdf");
        when(claimReceiptService.uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class)))
                .thenThrow(new IllegalArgumentException("Receipt file is required"));

        mockMvc.perform(multipart(receiptUrl())
                        .file(file)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Receipt file is required"));

        verify(claimReceiptService).uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class));
    }

    @Test
    void uploadReceiptShouldReturnConflictForDataIntegrityViolation()
            throws Exception {
        MockMultipartFile file = multipartFile("application/pdf", "receipt.pdf");
        when(claimReceiptService.uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate receipt"));

        mockMvc.perform(multipart(receiptUrl())
                        .file(file)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(
                        "The operation conflicts with existing database data"));

        verify(claimReceiptService).uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class));
    }

    @Test
    void uploadReceiptShouldPropagateUnexpectedExceptionWithoutConfiguredHandler()
            throws Exception {
        MockMultipartFile file = multipartFile("application/pdf", "receipt.pdf");
        when(claimReceiptService.uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class)))
                .thenThrow(new IllegalStateException("storage failure"));

        assertThrows(ServletException.class,
                () -> mockMvc.perform(multipart(receiptUrl())
                        .file(file)
                        .param("employeeId", EMPLOYEE_ID.toString())));

        verify(claimReceiptService).uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class));
    }

    @Test
    void getClaimReceiptsShouldReturnReceiptFieldsAndPassClaimAndEmployeeIds()
            throws Exception {
        ClaimReceiptResponse response = receiptResponse();
        when(claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(List.of(response));

        mockMvc.perform(get(receiptUrl())
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].receiptId").value(501))
                .andExpect(jsonPath("$[0].claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$[0].fileName").value("receipt.pdf"))
                .andExpect(jsonPath("$[0].contentType").value("application/pdf"))
                .andExpect(jsonPath("$[0].uploadedAt")
                        .value("2026-10-29T10:30:00"));

        verify(claimReceiptService).getClaimReceipts(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void getClaimReceiptsShouldReturnEmptyJsonArrayWhenNoReceiptsExist()
            throws Exception {
        when(claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(List.of());

        mockMvc.perform(get(receiptUrl())
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(claimReceiptService).getClaimReceipts(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void getClaimReceiptsShouldReturnBadRequestForIllegalArgumentException()
            throws Exception {
        when(claimReceiptService.getClaimReceipts(CLAIM_ID, EMPLOYEE_ID))
                .thenThrow(new IllegalArgumentException("Expense claim not found"));

        mockMvc.perform(get(receiptUrl())
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Expense claim not found"));

        verify(claimReceiptService).getClaimReceipts(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void downloadReceiptShouldReturnFileBytesAndAttachmentHeader()
            throws Exception {
        Long receiptId = 501L;
        byte[] content = new byte[]{10, 20, 30, 40};
        when(claimReceiptService.downloadReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID))
                .thenReturn(content);

        mockMvc.perform(get(receiptUrl() + "/" + receiptId + "/download")
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().bytes(content))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"receipt-501\""));

        verify(claimReceiptService).downloadReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID);
    }

    @Test
    void downloadReceiptShouldReturnBadRequestForIllegalArgumentException()
            throws Exception {
        Long receiptId = 501L;
        when(claimReceiptService.downloadReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID))
                .thenThrow(new IllegalArgumentException("Receipt not found"));

        mockMvc.perform(get(receiptUrl() + "/" + receiptId + "/download")
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Receipt not found"));

        verify(claimReceiptService).downloadReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID);
    }

    @Test
    void deleteReceiptShouldReturnNoContentAndPassIdsToService()
            throws Exception {
        Long receiptId = 501L;

        mockMvc.perform(delete(receiptUrl() + "/" + receiptId)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isNoContent());

        verify(claimReceiptService).deleteReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID);
    }

    @Test
    void deleteReceiptShouldReturnBadRequestForIllegalArgumentException()
            throws Exception {
        Long receiptId = 501L;
        doThrow(new IllegalArgumentException("Receipt not found"))
                .when(claimReceiptService)
                .deleteReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID);

        mockMvc.perform(delete(receiptUrl() + "/" + receiptId)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Receipt not found"));

        verify(claimReceiptService).deleteReceipt(CLAIM_ID, receiptId, EMPLOYEE_ID);
    }

    private void assertUploadSucceeds(String contentType, String fileName)
            throws Exception {
        MockMultipartFile file = multipartFile(contentType, fileName);
        when(claimReceiptService.uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(MultipartFile.class)))
                .thenReturn(receiptResponse());

        mockMvc.perform(multipart(receiptUrl())
                        .file(file)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptId").value(501))
                .andExpect(jsonPath("$.claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$.fileName").value("receipt.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"));

        ArgumentCaptor<MultipartFile> fileCaptor =
                ArgumentCaptor.forClass(MultipartFile.class);
        verify(claimReceiptService).uploadReceipt(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), fileCaptor.capture());
        MultipartFile passedFile = fileCaptor.getValue();
        assertEquals(fileName, passedFile.getOriginalFilename());
        assertEquals(contentType, passedFile.getContentType());
        assertArrayEquals(file.getBytes(), passedFile.getBytes());
    }

    private static MockMultipartFile multipartFile(
            String contentType, String fileName) {
        return new MockMultipartFile(
                "file", fileName, contentType,
                new byte[]{1, 2, 3, 4});
    }

    private static ClaimReceiptResponse receiptResponse() {
        ClaimReceiptResponse response = new ClaimReceiptResponse();
        response.setReceiptId(501L);
        response.setClaimId(CLAIM_ID);
        response.setFileName("receipt.pdf");
        response.setContentType("application/pdf");
        response.setUploadedAt(LocalDateTime.of(2026, 10, 29, 10, 30));
        return response;
    }

    private static String receiptUrl() {
        return "/api/expense-claims/" + CLAIM_ID + "/receipts";
    }
}
