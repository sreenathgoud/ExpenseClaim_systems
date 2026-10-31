package org.example.expenseservice.Repository;
import org.example.expenseservice.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpenseCategoryRepository
        extends JpaRepository<ExpenseCategory, Long> {

    Optional<ExpenseCategory> findByCategoryName(String categoryName);

    List<ExpenseCategory> findByActiveTrue();
}

