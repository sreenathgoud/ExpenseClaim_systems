
package org.example.repository;

import org.example.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentTransactionRepository
        extends JpaRepository<PaymentTransaction, Long> {

    List<PaymentTransaction>
    findByReimbursement_ReimbursementId(Long reimbursementId);
}
