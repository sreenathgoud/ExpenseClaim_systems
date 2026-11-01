package org.example.controller;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.service.ClaimApprovalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(ClaimApprovalController.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc(addFilters = false)
class ClaimApprovalControllerTest {
    private static final String APPROVAL_URL = "/api/claims/{claimId}/approval";
    private static final Principal MANAGER = () -> "42";

    @Autowired MockMvc mockMvc;
    @MockitoBean ClaimApprovalService service;

    @Test
    void submitsApprovalAndPassesAuthenticatedManagerIdentity() throws Exception {
        ClaimApproval approval = approval(1L, 7L, 42L, ClaimApproval.Decision.APPROVED, "Looks good");
        when(service.recordDecision(7L, 42L, ClaimApproval.Decision.APPROVED, "Looks good"))
                .thenReturn(new ClaimApprovalService.DecisionResult(approval, true));

        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .param("managerId", "999")
                        .content("""
                                {"decision":"APPROVED","comments":"Looks good","managerId":999}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approvalId").value(1))
                .andExpect(jsonPath("$.claimId").value(7))
                .andExpect(jsonPath("$.managerId").value(42))
                .andExpect(jsonPath("$.decision").value("APPROVED"))
                .andExpect(jsonPath("$.comments").value("Looks good"))
                .andExpect(jsonPath("$.decidedAt").value("2026-01-02T03:04:05"));
        verify(service).recordDecision(7L, 42L, ClaimApproval.Decision.APPROVED, "Looks good");
    }

    @Test
    void submitsRejection() throws Exception {
        ClaimApproval approval = approval(2L, 8L, 42L, ClaimApproval.Decision.REJECTED, "Missing receipt");
        when(service.recordDecision(8L, 42L, ClaimApproval.Decision.REJECTED, "Missing receipt"))
                .thenReturn(new ClaimApprovalService.DecisionResult(approval, true));

        mockMvc.perform(post(APPROVAL_URL, 8).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REJECTED","comments":"Missing receipt"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decision").value("REJECTED"))
                .andExpect(jsonPath("$.managerId").value(42));
    }

    @Test
    void duplicateDecisionReturnsConflict() throws Exception {
        when(service.recordDecision(7L, 42L, ClaimApproval.Decision.APPROVED, "Again"))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                        "A decision has already been recorded for claim 7"));

        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"comments\":\"Again\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.instance").value("/api/claims/7/approval"))
                .andExpect(jsonPath("$.detail").value("A decision has already been recorded for claim 7"));
    }

    @Test
    void invalidClaimIdReturnsBadRequest() throws Exception {
        when(service.recordDecision(0L, 42L, ClaimApproval.Decision.APPROVED, null))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "claimId must be a positive number"));

        mockMvc.perform(post(APPROVAL_URL, 0).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("claimId must be a positive number"));
    }

    @Test
    void missingDecisionReturnsValidationError() throws Exception {
        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"No decision\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.instance").value("/api/claims/7/approval"))
                .andExpect(jsonPath("$.detail").value("decision Decision is required"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectionWithoutReasonReturnsBadRequest() throws Exception {
        when(service.recordDecision(7L, 42L, ClaimApproval.Decision.REJECTED, " "))
                .thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "A rejection reason is required"));

        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\",\"comments\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A rejection reason is required"));
    }

    @Test
    void commentsOver500CharactersReturnValidationError() throws Exception {
        String longComment = "x".repeat(501);
        String json = "{\"decision\":\"APPROVED\",\"comments\":\"" + longComment + "\"}";
        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("comments Comments must be 500 characters or fewer"));
        verifyNoInteractions(service);
    }

    @Test
    void retrievesExistingApproval() throws Exception {
        when(service.getCurrentApproval(7L)).thenReturn(
                approval(1L, 7L, 42L, ClaimApproval.Decision.APPROVED, "Looks good"));

        mockMvc.perform(get(APPROVAL_URL, 7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalId").value(1))
                .andExpect(jsonPath("$.claimId").value(7))
                .andExpect(jsonPath("$.managerId").value(42))
                .andExpect(jsonPath("$.decision").value("APPROVED"))
                .andExpect(jsonPath("$.comments").value("Looks good"));
    }

    @Test
    void nonexistentApprovalReturnsNotFound() throws Exception {
        when(service.getCurrentApproval(99L)).thenThrow(new ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "No current approval exists for claim 99"));

        mockMvc.perform(get(APPROVAL_URL, 99))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.instance").value("/api/claims/99/approval"))
                .andExpect(jsonPath("$.detail").value("No current approval exists for claim 99"));
    }

    @Test
    void retrievesApprovalHistory() throws Exception {
        ApprovalHistory first = history(11L, 7L, 42L, ClaimApproval.Decision.APPROVED, "Looks good");
        ApprovalHistory second = history(12L, 7L, 43L, ClaimApproval.Decision.REJECTED, "Reversed");
        when(service.getApprovalHistory(7L)).thenReturn(List.of(first, second));

        mockMvc.perform(get(APPROVAL_URL + "/history", 7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].historyId").value(11))
                .andExpect(jsonPath("$[0].claimId").value(7))
                .andExpect(jsonPath("$[0].managerId").value(42))
                .andExpect(jsonPath("$[0].decision").value("APPROVED"))
                .andExpect(jsonPath("$[0].comments").value("Looks good"))
                .andExpect(jsonPath("$[0].actionAt").value("2026-01-02T03:04:05"))
                .andExpect(jsonPath("$[1].historyId").value(12))
                .andExpect(jsonPath("$[1].managerId").value(43))
                .andExpect(jsonPath("$[1].decision").value("REJECTED"));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post(APPROVAL_URL, 7).principal(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Request body is invalid or malformed."))
                .andExpect(jsonPath("$.instance").value("/api/claims/7/approval"));
        verifyNoInteractions(service);
    }

    @Test
    void unparseableAuthenticatedIdentityReturnsUnauthorized() throws Exception {
        mockMvc.perform(post(APPROVAL_URL, 7).principal(() -> "manager-x")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVED\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void unexpectedServiceExceptionReturnsSafeInternalServerProblemDetail() throws Exception {
        when(service.getCurrentApproval(7L)).thenThrow(new IllegalStateException(
                "SQL select * from claim_approvals; password=secret; internal.DatabaseFailure"));

        mockMvc.perform(get(APPROVAL_URL, 7))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.instance").value("/api/claims/7/approval"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("password=secret"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("DatabaseFailure"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("IllegalStateException"))));
    }

    private static ClaimApproval approval(Long id, Long claimId, Long managerId,
                                         ClaimApproval.Decision decision, String comments) {
        ClaimApproval approval = new ClaimApproval();
        approval.setApprovalId(id);
        approval.setClaimId(claimId);
        approval.setManagerId(managerId);
        approval.setDecision(decision);
        approval.setComments(comments);
        approval.setDecidedAt(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        return approval;
    }

    private static ApprovalHistory history(Long id, Long claimId, Long managerId,
                                          ClaimApproval.Decision decision, String comments) {
        ApprovalHistory history = new ApprovalHistory();
        history.setHistoryId(id);
        history.setClaimId(claimId);
        history.setManagerId(managerId);
        history.setDecision(decision);
        history.setComments(comments);
        history.setActionAt(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        return history;
    }
}
