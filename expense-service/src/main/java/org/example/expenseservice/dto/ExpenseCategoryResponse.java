package org.example.expenseservice.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExpenseCategoryResponse {

    private Long categoryId;
    private String categoryName;
    private String description;
    private boolean active;

    public ExpenseCategoryResponse() {
    }

    public ExpenseCategoryResponse(
            Long categoryId,
            String categoryName,
            String description,
            boolean active) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
        this.active = active;
    }

}
