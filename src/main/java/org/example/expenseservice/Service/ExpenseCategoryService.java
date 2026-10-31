package org.example.expenseservice.Service;

import org.example.expenseservice.Repository.ExpenseCategoryRepository;
import org.example.expenseservice.dto.ExpenseCategoryRequest;
import org.example.expenseservice.dto.ExpenseCategoryResponse;
import org.example.expenseservice.entity.ExpenseCategory;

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

    public ExpenseCategoryResponse createCategory(
            ExpenseCategoryRequest request) {

        String name = request.getCategoryName().trim();

        if (categoryRepository.findByCategoryName(name).isPresent()) {
            throw new IllegalArgumentException(
                    "Expense category already exists: " + name);
        }

        ExpenseCategory category = new ExpenseCategory();
        category.setCategoryName(name);

        String description = request.getDescription();
        category.setDescription(
                description == null || description.isBlank()
                        ? null : description.trim());

        category.setActive(true);

        return toResponse(categoryRepository.save(category));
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
    public ExpenseCategoryResponse getCategoryById(Long id) {
        return toResponse(findCategoryOrThrow(id));
    }

    public ExpenseCategoryResponse updateCategory(
            Long id, ExpenseCategoryRequest request) {

        ExpenseCategory category = findCategoryOrThrow(id);
        String name = request.getCategoryName().trim();

        categoryRepository.findByCategoryName(name)
                .filter(existing -> !existing.getCategoryId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "Expense category already exists: " + name);
                });

        category.setCategoryName(name);

        String description = request.getDescription();
        category.setDescription(
                description == null || description.isBlank()
                        ? null : description.trim());

        return toResponse(categoryRepository.save(category));
    }

    public ExpenseCategoryResponse updateCategoryStatus(
            Long id, boolean active) {

        ExpenseCategory category = findCategoryOrThrow(id);
        category.setActive(active);

        return toResponse(categoryRepository.save(category));
    }

    private ExpenseCategory findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Expense category not found: " + id));
    }

    private ExpenseCategoryResponse toResponse(
            ExpenseCategory category) {

        return new ExpenseCategoryResponse(
                category.getCategoryId(),
                category.getCategoryName(),
                category.getDescription(),
                category.isActive());
    }
}

