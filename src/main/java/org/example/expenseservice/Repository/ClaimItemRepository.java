package org.example.expenseservice.Repository;

import org.example.expenseservice.entity.ClaimItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimItemRepository
        extends JpaRepository<ClaimItem, Long> {
}