

package org.example.expenseservice.controller;
import org.example.expenseservice.Service.ExpenseCategoryService;
import org.example.expenseservice.dto.ExpenseCategoryResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseCategoryController.class)
@org.springframework.test.context.ActiveProfiles("test")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(addFilters = false)
class ExpenseCategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseCategoryService categoryService;

    @Test
    void getAllCategoriesShouldReturnOk() throws Exception {

        when(categoryService.getAllCategories())
                .thenReturn(List.of(
                        new ExpenseCategoryResponse(
                                1L,
                                "Travel",
                                "Travel expenses",
                                true
                        )
                ));

        mockMvc.perform(get("/api/expense-categories")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryId").value(1))
                .andExpect(jsonPath("$[0].categoryName").value("Travel"))
                .andExpect(jsonPath("$[0].description").value("Travel expenses"))
                .andExpect(jsonPath("$[0].active").value(true));
    }
    @Test
    void getActiveCategoriesShouldReturnOk() throws Exception {

        when(categoryService.getActiveCategories())
                .thenReturn(List.of(
                        new ExpenseCategoryResponse(
                                1L,
                                "Travel",
                                "Travel expenses",
                                true
                        )
                ));

        mockMvc.perform(get("/api/expense-categories/active")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryId").value(1))
                .andExpect(jsonPath("$[0].categoryName").value("Travel"))
                .andExpect(jsonPath("$[0].active").value(true));
    }
    @Test
    void getCategoryByIdShouldReturnOk() throws Exception {

        when(categoryService.getCategoryById(1L))
                .thenReturn(
                        new ExpenseCategoryResponse(
                                1L,
                                "Travel",
                                "Travel expenses",
                                true
                        )
                );

        mockMvc.perform(get("/api/expense-categories/{id}", 1L)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.categoryName").value("Travel"))
                .andExpect(jsonPath("$.description").value("Travel expenses"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createCategoryShouldReturnCreated() throws Exception {

        when(categoryService.createCategory(
                org.mockito.ArgumentMatchers.any(
                        org.example.expenseservice.dto.ExpenseCategoryRequest.class
                )
        )).thenReturn(
                new ExpenseCategoryResponse(
                        2L,
                        "Meals",
                        "Meal expenses",
                        true
                )
        );

        mockMvc.perform(post("/api/expense-categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "categoryName": "Meals",
                                "description": "Meal expenses"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryId").value(2))
                .andExpect(jsonPath("$.categoryName").value("Meals"))
                .andExpect(jsonPath("$.description").value("Meal expenses"))
                .andExpect(jsonPath("$.active").value(true));
    }
    @Test
    void updateCategoryShouldReturnOk() throws Exception {

        when(categoryService.updateCategory(
                org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.any(
                        org.example.expenseservice.dto.ExpenseCategoryRequest.class
                )
        )).thenReturn(
                new ExpenseCategoryResponse(
                        1L,
                        "Local Travel",
                        "Local travel expenses",
                        true
                )
        );

        mockMvc.perform(put("/api/expense-categories/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "categoryName": "Local Travel",
                                "description": "Local travel expenses"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.categoryName").value("Local Travel"))
                .andExpect(jsonPath("$.description").value("Local travel expenses"))
                .andExpect(jsonPath("$.active").value(true));
    }
    @Test
    void updateCategoryStatusShouldReturnOk() throws Exception {

        when(categoryService.updateCategoryStatus(1L, false))
                .thenReturn(
                        new ExpenseCategoryResponse(
                                1L,
                                "Travel",
                                "Travel expenses",
                                false
                        )
                );

        mockMvc.perform(patch("/api/expense-categories/{id}/status", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "active": false
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.categoryName").value("Travel"))
                .andExpect(jsonPath("$.active").value(false));
    }
}
