package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.entity.PaymentTransaction;
import org.example.service.PaymentTransactionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payment-transactions")
@RequiredArgsConstructor
public class PaymentTransactionController {

    private final PaymentTransactionService paymentTransactionService;

    // Create a payment transaction
    @PostMapping("/{reimbursementId}")
    public PaymentTransaction createPaymentTransaction(
            @PathVariable Long reimbursementId,
            @RequestBody PaymentTransaction transaction) {

        return paymentTransactionService.createPaymentTransaction(
                reimbursementId, transaction);
    }

    // Get all payment transactions
    @GetMapping
    public List<PaymentTransaction> getAllTransactions() {
        return paymentTransactionService.getAllTransactions();
    }

    // Get payment transaction by ID
    @GetMapping("/{id}/details")
    public PaymentTransaction getTransactionById(@PathVariable Long id) {
        return paymentTransactionService.getTransactionById(id);
    }

    // Get transactions for a reimbursement
    @GetMapping("/reimbursement/{reimbursementId}")
    public List<PaymentTransaction> getTransactionsByReimbursement(
            @PathVariable Long reimbursementId) {

        return paymentTransactionService
                .getTransactionsByReimbursement(reimbursementId);
    }

    // Delete a payment transaction
    @DeleteMapping("/{id}")
    public String deleteTransaction(@PathVariable Long id) {
        paymentTransactionService.deleteTransaction(id);
        return "Payment transaction deleted successfully";
    }
}
