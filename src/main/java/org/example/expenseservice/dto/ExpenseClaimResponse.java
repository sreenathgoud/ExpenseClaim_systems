package org.example.expenseservice.dto;



import org.example.expenseservice.entity.ExpenseClaim;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ExpenseClaimResponse {

    private Long claimId;
    private Long employeeId;
    private String claimDescription;
    private LocalDate claimDate;
    private BigDecimal claimAmount;
    private ExpenseClaim.ClaimStatus status;
    private LocalDateTime submittedAt;
    private LocalDateTime createdAt;
    private List<ExpenseClaimItemResponse> items = new ArrayList<>();
    public ExpenseClaimResponse() {
    }

}
