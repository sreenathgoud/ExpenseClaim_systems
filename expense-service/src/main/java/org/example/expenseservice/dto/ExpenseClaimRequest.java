package org.example.expenseservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    public String getClaimDescription() {
        return claimDescription;
    }

    public void setClaimDescription(String claimDescription) {
        this.claimDescription = claimDescription;
    }

    public LocalDate getClaimDate() {
        return claimDate;
    }

    public void setClaimDate(LocalDate claimDate) {
        this.claimDate = claimDate;
    }

    public List<ExpenseClaimItemRequest> getItems() {
        return items;
    }

    public void setItems(List<ExpenseClaimItemRequest> items) {
        this.items = items;
    }
}
