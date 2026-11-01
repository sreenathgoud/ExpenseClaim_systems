
package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.entity.FinanceStatus;
import org.example.entity.PaymentStatus;
import org.example.entity.PaymentTransaction;
import org.example.entity.Reimbursement;
import org.example.entity.TransactionStatus;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.ReimbursementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ReimbursementRepository reimbursementRepository;

    @Transactional
    public PaymentTransaction createPaymentTransaction(
            Long reimbursementId, PaymentTransaction transaction) {

        Reimbursement reimbursement = reimbursementRepository
                .findById(reimbursementId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reimbursement not found with ID: " + reimbursementId));

        if (reimbursement.getFinanceStatus() != FinanceStatus.VERIFIED) {
            throw new IllegalArgumentException(
                    "Only verified reimbursements can be paid");
        }

        if (reimbursement.getApprovedAmount() == null) {
            throw new IllegalArgumentException(
                    "Approved amount is not available");
        }

        if (transaction == null || transaction.getAmount() == null
                || transaction.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero");
        }

        if (transaction.getAmount().compareTo(
                reimbursement.getApprovedAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount cannot exceed the approved amount");
        }

        if (transaction.getStatus() == TransactionStatus.COMPLETED) {
            reimbursement.setPaymentStatus(PaymentStatus.COMPLETED);
            reimbursement.setPaidAt(LocalDateTime.now());
        } else if (transaction.getStatus() == TransactionStatus.PENDING) {
            reimbursement.setPaymentStatus(PaymentStatus.PROCESSING);
        } else if (transaction.getStatus() == TransactionStatus.FAILED) {
            reimbursement.setPaymentStatus(PaymentStatus.FAILED);
        }

        transaction.setReimbursement(reimbursement);

        PaymentTransaction savedTransaction =
                paymentTransactionRepository.save(transaction);

        reimbursementRepository.save(reimbursement);

        return savedTransaction;
    }

    public List<PaymentTransaction> getAllTransactions() {
        return paymentTransactionRepository.findAll();
    }

    public PaymentTransaction getTransactionById(Long id) {
        return paymentTransactionRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment transaction not found with ID: " + id));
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
