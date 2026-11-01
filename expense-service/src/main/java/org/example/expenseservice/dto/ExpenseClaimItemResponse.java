package org.example.expenseservice.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class ExpenseClaimItemResponse {

    private Long itemId;
    private Long categoryId;
    private String categoryName;
    private String description;
    private BigDecimal amount;
    private LocalDate expenseDate;

    public ExpenseClaimItemResponse() {
    }

}
