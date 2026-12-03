package tn.isetkebili.transaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import tn.isetkebili.transaction.client.AccountResponse;
import tn.isetkebili.transaction.client.AccountServiceClient;
import tn.isetkebili.transaction.client.NotificationServiceClient;
import tn.isetkebili.transaction.dto.TransferRequest;
import tn.isetkebili.transaction.entity.Transaction;
import tn.isetkebili.transaction.entity.TransactionStatus;
import tn.isetkebili.transaction.exception.TransferFailedException;
import tn.isetkebili.transaction.repository.TransactionRepository;

class TransactionServiceTest {
    private TransactionRepository repository;
    private AccountServiceClient accountClient;
    private NotificationServiceClient notificationClient;
    private TransactionService service;

    @BeforeEach
    void setUp() {
        repository = org.mockito.Mockito.mock(TransactionRepository.class);
        accountClient = org.mockito.Mockito.mock(AccountServiceClient.class);
        notificationClient = org.mockito.Mockito.mock(NotificationServiceClient.class);
        service = new TransactionService(repository, accountClient, notificationClient);
        AtomicLong ids = new AtomicLong(40);
        when(repository.saveAndFlush(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction transaction = invocation.getArgument(0);
            setField(transaction, "id", ids.incrementAndGet());
            if (transaction.getTransactionDate() == null) {
                setField(transaction, "transactionDate", LocalDateTime.now());
            }
            return transaction;
        });
        when(accountClient.getAccount(10L)).thenReturn(new AccountResponse(10L, "SRC-10", 100L,
                new BigDecimal("1000.00"), "ACTIVE"));
        when(accountClient.getAccount(20L)).thenReturn(new AccountResponse(20L, "DST-20", 200L,
                new BigDecimal("300.00"), "ACTIVE"));
    }

    @Test
    void transferDebitsCreditsPersistsCompletedAndNotifiesBothCustomers() {
        Transaction result = service.transfer(new TransferRequest(10L, 20L, new BigDecimal("250.00")));

        assertEquals(TransactionStatus.COMPLETED, result.getStatus());
        assertEquals(0, new BigDecimal("250.00").compareTo(result.getAmount()));
        verify(accountClient).debit(10L, new BigDecimal("250.00"));
        verify(accountClient).credit(20L, new BigDecimal("250.00"));
        verify(notificationClient).sendTransferCompleted(100L,
                "Transfer " + result.getId() + " of 250.00 to account DST-20 completed");
        verify(notificationClient).sendTransferCompleted(200L,
                "Transfer " + result.getId() + " of 250.00 from account SRC-10 completed");
        verify(repository, times(2)).saveAndFlush(any(Transaction.class));
    }

    @Test
    void failedDestinationCreditAttemptsRefundAndPersistsFailure() {
        doThrow(HttpClientErrorException.create(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds",
                org.springframework.http.HttpHeaders.EMPTY, new byte[0], null))
                .doNothing().when(accountClient).credit(anyLong(), any(BigDecimal.class));

        TransferFailedException exception = assertThrows(TransferFailedException.class,
                () -> service.transfer(new TransferRequest(10L, 20L, new BigDecimal("250.00"))));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatus());
        verify(accountClient).debit(10L, new BigDecimal("250.00"));
        verify(accountClient).credit(20L, new BigDecimal("250.00"));
        verify(accountClient).credit(10L, new BigDecimal("250.00"));
        verify(notificationClient, never()).sendTransferCompleted(anyLong(), any());
        verify(repository, times(2)).saveAndFlush(any(Transaction.class));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = Transaction.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
