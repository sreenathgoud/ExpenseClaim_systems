package org.example.expenseservice.controller;

import org.example.expenseservice.Service.ExpenseClaimService;
import org.example.expenseservice.dto.ExpenseClaimItemRequest;
import org.example.expenseservice.dto.ExpenseClaimItemResponse;
import org.example.expenseservice.dto.ExpenseClaimRequest;
import org.example.expenseservice.dto.ExpenseClaimResponse;
import org.example.expenseservice.entity.ExpenseClaim;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseClaimController.class)
@org.springframework.test.context.ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(addFilters = false)
class ExpenseClaimControllerTest {

    private static final Long EMPLOYEE_ID = 42L;
    private static final Long CLAIM_ID = 100L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ExpenseClaimService expenseClaimService;

    @Test
    void createClaimShouldReturnCreatedAndPassEmployeeAndRequestToService()
            throws Exception {
        ExpenseClaimResponse response = claimResponse(CLAIM_ID);
        when(expenseClaimService.createClaim(
                eq(EMPLOYEE_ID), any(ExpenseClaimRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/expense-claims")
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$.employeeId").value(EMPLOYEE_ID))
                .andExpect(jsonPath("$.claimAmount").value(25.50))
                .andExpect(jsonPath("$.items[0].categoryId").value(1));

        var requestCaptor = org.mockito.ArgumentCaptor
                .forClass(ExpenseClaimRequest.class);
        verify(expenseClaimService).createClaim(eq(EMPLOYEE_ID), requestCaptor.capture());
        ExpenseClaimRequest passedRequest = requestCaptor.getValue();
        assertEquals("Business trip", passedRequest.getClaimDescription());
        assertEquals(LocalDate.of(2026, 10, 29), passedRequest.getClaimDate());
        assertEquals(1, passedRequest.getItems().size());
        assertEquals(1L, passedRequest.getItems().get(0).getCategoryId());
        assertEquals(new BigDecimal("25.50"),
                passedRequest.getItems().get(0).getAmount());
    }

    @Test
    void createClaimShouldReturnBadRequestForInvalidRequestData() throws Exception {
        ExpenseClaimRequest request = validRequest();
        request.setItems(List.of());

        mockMvc.perform(post("/api/expense-claims")
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.items").value(
                        "At least one expense item is required"));

        verifyNoInteractions(expenseClaimService);
    }

    @Test
    void getEmployeeClaimsShouldReturnClaims() throws Exception {
        when(expenseClaimService.getEmployeeClaims(EMPLOYEE_ID))
                .thenReturn(List.of(claimResponse(CLAIM_ID)));

        mockMvc.perform(get("/api/expense-claims")
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$[0].employeeId").value(EMPLOYEE_ID))
                .andExpect(jsonPath("$[0].status").value("DRAFT"));

        verify(expenseClaimService).getEmployeeClaims(EMPLOYEE_ID);
    }

    @Test
    void getEmployeeClaimsShouldReturnEmptyListWhenNoClaimsExist() throws Exception {
        when(expenseClaimService.getEmployeeClaims(EMPLOYEE_ID))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/expense-claims")
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(expenseClaimService).getEmployeeClaims(EMPLOYEE_ID);
    }

    @Test
    void getClaimByIdShouldReturnExistingClaim() throws Exception {
        when(expenseClaimService.getClaimById(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(claimResponse(CLAIM_ID));

        mockMvc.perform(get("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$.employeeId").value(EMPLOYEE_ID))
                .andExpect(jsonPath("$.items[0].categoryName").value("Travel"));

        verify(expenseClaimService).getClaimById(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void getClaimByIdShouldHandleMissingClaimThroughExceptionHandler()
            throws Exception {
        when(expenseClaimService.getClaimById(CLAIM_ID, EMPLOYEE_ID))
                .thenThrow(new IllegalArgumentException("Expense claim not found"));

        mockMvc.perform(get("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Expense claim not found"));

        verify(expenseClaimService).getClaimById(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void updateClaimShouldReturnUpdatedClaim() throws Exception {
        when(expenseClaimService.updateClaim(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(ExpenseClaimRequest.class)))
                .thenReturn(claimResponse(CLAIM_ID));

        mockMvc.perform(put("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$.claimAmount").value(25.50));

        verify(expenseClaimService).updateClaim(
                eq(CLAIM_ID), eq(EMPLOYEE_ID), any(ExpenseClaimRequest.class));
    }

    @Test
    void updateClaimShouldReturnBadRequestForInvalidRequestData() throws Exception {
        ExpenseClaimRequest request = validRequest();
        request.setItems(List.of());

        mockMvc.perform(put("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.items").value(
                        "At least one expense item is required"));

        verifyNoInteractions(expenseClaimService);
    }

    @Test
    void deleteClaimShouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(expenseClaimService).deleteClaim(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void deleteClaimShouldHandleServiceError() throws Exception {
        org.mockito.Mockito.doThrow(
                        new IllegalArgumentException("Only DRAFT claims can be deleted"))
                .when(expenseClaimService).deleteClaim(CLAIM_ID, EMPLOYEE_ID);

        mockMvc.perform(delete("/api/expense-claims/{claimId}", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Only DRAFT claims can be deleted"));

        verify(expenseClaimService).deleteClaim(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void submitClaimShouldReturnSubmittedClaim() throws Exception {
        ExpenseClaimResponse response = claimResponse(CLAIM_ID);
        response.setStatus(ExpenseClaim.ClaimStatus.SUBMITTED);
        when(expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID))
                .thenReturn(response);

        mockMvc.perform(patch("/api/expense-claims/{claimId}/submit", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(CLAIM_ID))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        verify(expenseClaimService).submitClaim(CLAIM_ID, EMPLOYEE_ID);
    }

    @Test
    void submitClaimShouldHandleInvalidSubmission() throws Exception {
        when(expenseClaimService.submitClaim(CLAIM_ID, EMPLOYEE_ID))
                .thenThrow(new IllegalArgumentException(
                        "At least one receipt must be uploaded before submission"));

        mockMvc.perform(patch("/api/expense-claims/{claimId}/submit", CLAIM_ID)
                        .param("employeeId", EMPLOYEE_ID.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "At least one receipt must be uploaded before submission"));

        verify(expenseClaimService).submitClaim(CLAIM_ID, EMPLOYEE_ID);
    }

    private static ExpenseClaimRequest validRequest() {
        ExpenseClaimItemRequest item = new ExpenseClaimItemRequest();
        item.setCategoryId(1L);
        item.setDescription("Airport taxi");
        item.setAmount(new BigDecimal("25.50"));
        item.setExpenseDate(LocalDate.of(2026, 10, 29));

        ExpenseClaimRequest request = new ExpenseClaimRequest();
        request.setClaimDescription("Business trip");
        request.setClaimDate(LocalDate.of(2026, 10, 29));
        request.setItems(List.of(item));
        return request;
    }

    private static ExpenseClaimResponse claimResponse(Long claimId) {
        ExpenseClaimItemResponse item = new ExpenseClaimItemResponse();
        item.setItemId(501L);
        item.setCategoryId(1L);
        item.setCategoryName("Travel");
        item.setDescription("Airport taxi");
        item.setAmount(new BigDecimal("25.50"));
        item.setExpenseDate(LocalDate.of(2026, 10, 29));

        ExpenseClaimResponse response = new ExpenseClaimResponse();
        response.setClaimId(claimId);
        response.setEmployeeId(EMPLOYEE_ID);
        response.setClaimDescription("Business trip");
        response.setClaimDate(LocalDate.of(2026, 10, 29));
        response.setClaimAmount(new BigDecimal("25.50"));
        response.setStatus(ExpenseClaim.ClaimStatus.DRAFT);
        response.setItems(List.of(item));
        return response;
    }
}
