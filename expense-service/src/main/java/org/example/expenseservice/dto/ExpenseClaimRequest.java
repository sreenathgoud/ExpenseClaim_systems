package org.example.expenseservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ExpenseClaimRequest {

    @Size(max = 2000, message = "Claim description cannot exceed 2000 characters")
    private String claimDescription;

    @NotNull(message = "Claim date is required")
    private LocalDate claimDate;

    @NotNull(message = "Expense items are required")
    @Size(min = 1, message = "At least one expense item is required")
    @Valid
    private List<ExpenseClaimItemRequest> items = new ArrayList<>();

    public ExpenseClaimRequest() {
    }


    @NotNull(message = "Claim date is required")
    @PastOrPresent(message = "Claim date cannot be in the future")
    private LocalDate claimDate;

}
