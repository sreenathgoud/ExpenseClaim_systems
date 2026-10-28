package org.example.expenseservice.Service;
import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.dto.ExpenseCategoryRequest;
import org.example.expenseservice.dto.ExpenseCategoryResponse;
import org.example.expenseservice.entity.ExpenseCategory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
        import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseCategoryServiceTest {

    @Mock
    private ExpenseCategoryRepository categoryRepository;

    @InjectMocks
    private ExpenseCategoryService categoryService;

    private ExpenseCategory category;

    @BeforeEach
    void setUp() {
        category = new ExpenseCategory();
        category.setCategoryId(1L);
        category.setCategoryName("Travel");
        category.setDescription("Travel expenses");
        category.setActive(true);
    }

    @Test
    void createCategoryShouldSucceed() {
        ExpenseCategoryRequest request = new ExpenseCategoryRequest();
        request.setCategoryName("Travel");
        request.setDescription("Travel expenses");

        when(categoryRepository.findByCategoryName("Travel"))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(any(ExpenseCategory.class)))
                .thenReturn(category);

        ExpenseCategoryResponse response =
                categoryService.createCategory(request);

        assertEquals("Travel", response.getCategoryName());
        assertTrue(response.isActive());
        verify(categoryRepository).save(any(ExpenseCategory.class));
    }

    @Test
    void createCategoryShouldRejectDuplicateName() {
        ExpenseCategoryRequest request = new ExpenseCategoryRequest();
        request.setCategoryName("Travel");

        when(categoryRepository.findByCategoryName("Travel"))
                .thenReturn(Optional.of(category));

        assertThrows(IllegalArgumentException.class,
                () -> categoryService.createCategory(request));

        verify(categoryRepository, never()).save(any(ExpenseCategory.class));
    }

    @Test
    void getAllCategoriesShouldReturnCategories() {
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        List<ExpenseCategoryResponse> responses =
                categoryService.getAllCategories();

        assertEquals(1, responses.size());
        assertEquals("Travel", responses.get(0).getCategoryName());
    }

    @Test
    void getActiveCategoriesShouldReturnActiveCategories() {
        when(categoryRepository.findByActiveTrue())
                .thenReturn(List.of(category));

        List<ExpenseCategoryResponse> responses =
                categoryService.getActiveCategories();

        assertEquals(1, responses.size());
        assertTrue(responses.get(0).isActive());
    }

    @Test
    void getCategoryByIdShouldReturnCategory() {
        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        ExpenseCategoryResponse response =
                categoryService.getCategoryById(1L);

        assertEquals(1L, response.getCategoryId());
        assertEquals("Travel", response.getCategoryName());
    }

    @Test
    void getCategoryByIdShouldThrowWhenNotFound() {
        when(categoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> categoryService.getCategoryById(99L));
    }

    @Test
    void updateCategoryStatusShouldChangeStatus() {
        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));
        when(categoryRepository.save(any(ExpenseCategory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExpenseCategoryResponse response =
                categoryService.updateCategoryStatus(1L, false);

        assertFalse(response.isActive());
        verify(categoryRepository).save(category);
    }
}
