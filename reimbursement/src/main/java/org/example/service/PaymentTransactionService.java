
package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.PaymentTransaction;
import org.example.entity.Reimbursement;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.ReimbursementRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ReimbursementRepository reimbursementRepository;

    public PaymentTransaction createPaymentTransaction(
            Long reimbursementId, PaymentTransaction transaction) {

        Reimbursement reimbursement = reimbursementRepository
                .findById(reimbursementId)
                .orElseThrow(() ->
                        new RuntimeException("Reimbursement not found"));

        transaction.setReimbursement(reimbursement);

        return paymentTransactionRepository.save(transaction);
    }

    public List<PaymentTransaction> getAllTransactions() {
        return paymentTransactionRepository.findAll();
    }

    public PaymentTransaction getTransactionById(Long id) {
        return paymentTransactionRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Payment transaction not found"));
    }

    public List<PaymentTransaction> getTransactionsByReimbursement(
            Long reimbursementId) {

        return paymentTransactionRepository
                .findByReimbursement_ReimbursementId(reimbursementId);
    }

    public void deleteTransaction(Long id) {
        PaymentTransaction transaction = getTransactionById(id);
        paymentTransactionRepository.delete(transaction);
    }
}
