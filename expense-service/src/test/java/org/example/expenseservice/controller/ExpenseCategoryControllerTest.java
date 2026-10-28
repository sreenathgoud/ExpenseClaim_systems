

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseCategoryController.class)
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
}
