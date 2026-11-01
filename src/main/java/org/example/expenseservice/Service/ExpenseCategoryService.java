
package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.dto.ExpenseCategoryRequest;
import org.example.expenseservice.dto.ExpenseCategoryResponse;
import org.example.expenseservice.entity.ExpenseCategory;

import org.example.expenseservice.Exception.ResourceNotFoundException;
import org.example.expenseservice.Exception.BusinessConflictException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ExpenseCategoryService {

    private final ExpenseCategoryRepository categoryRepository;

    public ExpenseCategoryService(
            ExpenseCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // Create a new expense category
    public ExpenseCategoryResponse createCategory(
            ExpenseCategoryRequest request) {

        String name = validateCategoryName(
                request == null ? null : request.getCategoryName());

        if (categoryRepository.findByCategoryName(name).isPresent()) {
            throw new BusinessConflictException(
                    "Expense category already exists: " + name);
        }

        ExpenseCategory category = new ExpenseCategory();

        category.setCategoryName(name);

        String description = request.getDescription();

        category.setDescription(
                description == null || description.isBlank()
                        ? null
                        : description.trim());

        category.setActive(true);

        return toResponse(categoryRepository.save(category));
    }

    // Get all expense categories
    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get only active expense categories
    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getActiveCategories() {

        return categoryRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get category by ID
    @Transactional(readOnly = true)
    public ExpenseCategoryResponse getCategoryById(Long id) {

        return toResponse(findCategoryOrThrow(id));
    }

    // Update an existing category
    public ExpenseCategoryResponse updateCategory(
            Long id,
            ExpenseCategoryRequest request) {

        ExpenseCategory category = findCategoryOrThrow(id);

        String name = validateCategoryName(
                request == null ? null : request.getCategoryName());

        categoryRepository.findByCategoryName(name)
                .filter(existing ->
                        !existing.getCategoryId().equals(id))
                .ifPresent(existing -> {
                    throw new BusinessConflictException(
                            "Expense category already exists: " + name);
                });

        category.setCategoryName(name);

        String description = request.getDescription();

        category.setDescription(
                description == null || description.isBlank()
                        ? null
                        : description.trim());

        return toResponse(categoryRepository.save(category));
    }

    // Activate or deactivate a category
    public ExpenseCategoryResponse updateCategoryStatus(
            Long id,
            boolean active) {

        ExpenseCategory category = findCategoryOrThrow(id);

        category.setActive(active);

        return toResponse(categoryRepository.save(category));
    }

    // Find category or throw 404
    private ExpenseCategory findCategoryOrThrow(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense category not found: " + id));
    }

    // Validate category name
    private String validateCategoryName(String categoryName) {

        if (categoryName == null || categoryName.isBlank()) {
            throw new IllegalArgumentException(
                    "Category name is required");
        }

        return categoryName.trim();
    }

    // Convert entity to response DTO
    private ExpenseCategoryResponse toResponse(
            ExpenseCategory category) {

        return new ExpenseCategoryResponse(
                category.getCategoryId(),
                category.getCategoryName(),
                category.getDescription(),
                category.isActive());
    }
}

