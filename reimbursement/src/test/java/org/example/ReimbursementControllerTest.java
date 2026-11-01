package org.example;

import org.example.dto.ReimbursementRequestDTO;
import org.example.entity.Reimbursement;
import org.example.service.ExpenseClaimClient;
import org.example.service.ReimbursementService;
import org.example.controller.ReimbursementController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReimbursementControllerTest {

    @Mock
    private ReimbursementService reimbursementService;

    @Mock
    private ExpenseClaimClient expenseClaimClient;

    @InjectMocks
    private ReimbursementController reimbursementController;

    @Test
    void managerCanCreateReimbursementOnlyForActualClaimOwner() {
        Jwt managerToken = managerToken();
        ReimbursementRequestDTO request = request(10L, 22L);
        Reimbursement reimbursement = new Reimbursement();
        reimbursement.setClaimId(10L);
        reimbursement.setEmployeeId(22L);
        reimbursement.setReimbursementId(4L);

        when(expenseClaimClient.getClaimOwnerEmployeeId(10L, "manager-token"))
                .thenReturn(22L);
        when(reimbursementService.createReimbursement(request)).thenReturn(reimbursement);

        var response = reimbursementController.createReimbursement(request, managerToken);

        assertEquals(4L, response.getReimbursementId());
        verify(reimbursementService).createReimbursement(request);
    }

    @Test
    void managerCannotAssociateAnotherEmployeesIdentityWithClaim() {
        ReimbursementRequestDTO request = request(10L, 22L);
        when(expenseClaimClient.getClaimOwnerEmployeeId(10L, "manager-token"))
                .thenReturn(33L);

        assertThrows(ResponseStatusException.class,
                () -> reimbursementController.createReimbursement(request, managerToken()));

        verify(reimbursementService, never()).createReimbursement(any());
    }

    @Test
    void employeeLookupBackfillsOwnerOnlyAfterExpenseServiceConfirmsOwnership() {
        Jwt employeeToken = Jwt.withTokenValue("employee-token")
                .header("alg", "none")
                .subject("8")
                .claim("role", "EMPLOYEE")
                .claim("employeeId", 22L)
                .build();
        Reimbursement legacy = new Reimbursement();
        legacy.setReimbursementId(4L);
        legacy.setClaimId(10L);
        Reimbursement owned = new Reimbursement();
        owned.setReimbursementId(4L);
        owned.setClaimId(10L);
        owned.setEmployeeId(22L);

        when(reimbursementService.getReimbursementByClaimId(10L)).thenReturn(legacy);
        when(expenseClaimClient.getEmployeeClaimOwnerEmployeeId(10L, "employee-token"))
                .thenReturn(22L);
        when(reimbursementService.assignEmployeeOwnerIfMissing(4L, 22L))
                .thenReturn(owned);

        var response = reimbursementController.getReimbursementByClaimId(10L, employeeToken);

        assertEquals(10L, response.getClaimId());
        verify(reimbursementService).assignEmployeeOwnerIfMissing(4L, 22L);
    }

    private static Jwt managerToken() {
        return Jwt.withTokenValue("manager-token")
                .header("alg", "none")
                .subject("5")
                .claim("role", "MANAGER")
                .claim("employeeId", 12L)
                .claim("managerDepartmentId", 7L)
                .claim("managedEmployeeIds", List.of(22L))
                .build();
    }

    private static ReimbursementRequestDTO request(Long claimId, Long employeeId) {
        ReimbursementRequestDTO request = new ReimbursementRequestDTO();
        request.setClaimId(claimId);
        request.setEmployeeId(employeeId);
        return request;
    }
}
