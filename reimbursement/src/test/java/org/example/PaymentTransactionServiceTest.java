
package org.example;

import org.example.entity.FinanceStatus;
import org.example.entity.PaymentMode;
import org.example.entity.PaymentStatus;
import org.example.entity.PaymentTransaction;
import org.example.entity.Reimbursement;
import org.example.entity.TransactionStatus;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.ReimbursementRepository;
import org.example.service.PaymentTransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentTransactionServiceTest {

    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;

    @Mock
    private ReimbursementRepository reimbursementRepository;

    @InjectMocks
    private PaymentTransactionService paymentTransactionService;

    private Reimbursement reimbursement;
    private PaymentTransaction transaction;

    @BeforeEach
    void setUp() {
        reimbursement = new Reimbursement();
        reimbursement.setReimbursementId(1L);
        reimbursement.setClaimId(101L);

        transaction = new PaymentTransaction();
        transaction.setAmount(new BigDecimal("5000.00"));
        transaction.setPaymentMode(PaymentMode.UPI);
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setTransactionRef("TXN1001");
    }

    @Test
    void createPaymentTransactionSuccessfully() {

        reimbursement.setFinanceStatus(FinanceStatus.VERIFIED);
        reimbursement.setApprovedAmount(new BigDecimal("5000.00"));

        when(reimbursementRepository.findById(1L))
                .thenReturn(Optional.of(reimbursement));

        when(paymentTransactionRepository.save(transaction))
                .thenReturn(transaction);

        PaymentTransaction result =
                paymentTransactionService.createPaymentTransaction(1L, transaction);

        assertNotNull(result);
        assertEquals(reimbursement, result.getReimbursement());
        assertEquals(new BigDecimal("5000.00"), result.getAmount());
        assertEquals(PaymentStatus.COMPLETED, reimbursement.getPaymentStatus());
        assertNotNull(reimbursement.getPaidAt());

        verify(paymentTransactionRepository).save(transaction);
        verify(reimbursementRepository).save(reimbursement);
    }

    @Test
    void createPaymentTransactionWithInvalidReimbursement() {

        when(reimbursementRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                paymentTransactionService.createPaymentTransaction(999L, transaction));

        verify(paymentTransactionRepository, never()).save(any());
    }

    @Test
    void getAllTransactionsSuccessfully() {

        when(paymentTransactionRepository.findAll())
                .thenReturn(List.of(transaction));

        List<PaymentTransaction> result =
                paymentTransactionService.getAllTransactions();

        assertEquals(1, result.size());
    }

    @Test
    void getTransactionByIdSuccessfully() {

        when(paymentTransactionRepository.findById(1L))
                .thenReturn(Optional.of(transaction));

        PaymentTransaction result =
                paymentTransactionService.getTransactionById(1L);

        assertNotNull(result);
    }

    @Test
    void getTransactionByInvalidId() {

        when(paymentTransactionRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                paymentTransactionService.getTransactionById(999L));
    }

    @Test
    void getTransactionsByReimbursementSuccessfully() {

        when(paymentTransactionRepository
                .findByReimbursement_ReimbursementId(1L))
                .thenReturn(List.of(transaction));

        List<PaymentTransaction> result =
                paymentTransactionService.getTransactionsByReimbursement(1L);

        assertEquals(1, result.size());
    }

    @Test
    void deleteTransactionSuccessfully() {

        when(paymentTransactionRepository.findById(1L))
                .thenReturn(Optional.of(transaction));

        paymentTransactionService.deleteTransaction(1L);

        verify(paymentTransactionRepository).delete(transaction);
    }

    @Test
    void deleteTransactionWithInvalidId() {

        when(paymentTransactionRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                paymentTransactionService.deleteTransaction(999L));

        verify(paymentTransactionRepository, never()).delete(any());
    }
}
