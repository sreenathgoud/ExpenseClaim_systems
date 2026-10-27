package org.example.expenseservice.Service;


import org.springframework.transaction.annotation.Transactional;
import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.dto.ExpenseCategoryRequest;
import org.example.expenseservice.dto.ExpenseCategoryResponse;
import org.example.expenseservice.entity.ExpenseCategory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExpenseCategoryService {

    private final ExpenseCategoryRepository categoryRepository;

    public ExpenseCategoryService(
            ExpenseCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ExpenseCategoryResponse createCategory(
            ExpenseCategoryRequest request) {

        String categoryName = request.getCategoryName().trim();

        boolean alreadyExists = categoryRepository
                .findByCategoryName(categoryName)
                .isPresent();

        if (alreadyExists) {
            throw new IllegalArgumentException(
                    "An expense category with this name already exists");
        }

        ExpenseCategory category = new ExpenseCategory();
        category.setCategoryName(categoryName);
        category.setDescription(normalizeDescription(request.getDescription()));
        category.setActive(true);

        ExpenseCategory savedCategory = categoryRepository.save(category);

        return toResponse(savedCategory);
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExpenseCategoryResponse getCategoryById(Long categoryId) {
        ExpenseCategory category = findCategoryOrThrow(categoryId);
        return toResponse(category);
    }

    @Transactional
    public ExpenseCategoryResponse updateCategory(
            Long categoryId,
            ExpenseCategoryRequest request) {

        ExpenseCategory category = findCategoryOrThrow(categoryId);
        String categoryName = request.getCategoryName().trim();

        categoryRepository.findByCategoryName(categoryName)
                .filter(existing -> !existing.getCategoryId().equals(categoryId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "An expense category with this name already exists");
                });

        category.setCategoryName(categoryName);
        category.setDescription(normalizeDescription(request.getDescription()));

        ExpenseCategory updatedCategory = categoryRepository.save(category);

        return toResponse(updatedCategory);
    }

    @Transactional
    public ExpenseCategoryResponse updateCategoryStatus(
            Long categoryId,
            boolean active) {

        ExpenseCategory category = findCategoryOrThrow(categoryId);
        category.setActive(active);

        ExpenseCategory updatedCategory = categoryRepository.save(category);

        return toResponse(updatedCategory);
    }

    private ExpenseCategory findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Expense category not found with ID: " + categoryId));
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private ExpenseCategoryResponse toResponse(ExpenseCategory category) {
        return new ExpenseCategoryResponse(
                category.getCategoryId(),
                category.getCategoryName(),
                category.getDescription(),
                category.isActive()
        );
    }
}
