package org.example.expenseservice.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class ExpenseClaimItemRequest {

    @NotNull(message = "Expense category is required")
    private Long categoryId;

    @Size(max = 255, message = "Description cannot exceed 255 characters")
    private String description;

    @NotNull(message = "Expense amount is required")
    @DecimalMin(value = "0.00", inclusive = false,
            message = "Expense amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Expense date is required")
    private LocalDate expenseDate;

    public ExpenseClaimItemRequest() {
    }
    @NotNull(message = "Expense date is required")
    @PastOrPresent(message = "Expense date cannot be in the future")
    private LocalDate expenseDate;
    @NotNull(message = "Expense amount is required")
    @DecimalMin(value = "0.00", inclusive = false,
            message = "Expense amount must be greater than zero")
    @DecimalMax(value = "500000.00",
            message = "Individual expense cannot exceed 500000")
    private BigDecimal amount;
}
