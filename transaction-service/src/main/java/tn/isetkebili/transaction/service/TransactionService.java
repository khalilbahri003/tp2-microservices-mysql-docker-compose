package tn.isetkebili.transaction.service;

import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import tn.isetkebili.transaction.client.AccountResponse;
import tn.isetkebili.transaction.client.AccountServiceClient;
import tn.isetkebili.transaction.client.NotificationServiceClient;
import tn.isetkebili.transaction.dto.TransferRequest;
import tn.isetkebili.transaction.entity.Transaction;
import tn.isetkebili.transaction.entity.TransactionStatus;
import tn.isetkebili.transaction.exception.ServiceException;
import tn.isetkebili.transaction.exception.TransferFailedException;
import tn.isetkebili.transaction.repository.TransactionRepository;

@Service
public class TransactionService {
    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);
    private final TransactionRepository repository;
    private final AccountServiceClient accountClient;
    private final NotificationServiceClient notificationClient;

    public TransactionService(TransactionRepository repository, AccountServiceClient accountClient,
                              NotificationServiceClient notificationClient) {
        this.repository = repository;
        this.accountClient = accountClient;
        this.notificationClient = notificationClient;
    }

    public Transaction transfer(TransferRequest request) {
        return transfer(request, null);
    }

    public Transaction transfer(TransferRequest request, String idempotencyKey) {
        String key = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        if (key != null) {
            var existing = repository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        if (request.sourceAccountId().equals(request.destinationAccountId())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Source and destination accounts must be different");
        }
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Transfer amount must be greater than zero");
        }

        AccountResponse source = requireActiveAccount(request.sourceAccountId());
        AccountResponse destination = requireActiveAccount(request.destinationAccountId());

        Transaction transaction = new Transaction(
                request.sourceAccountId(), request.destinationAccountId(), request.amount());
        transaction.setIdempotencyKey(key);
        try {
            transaction = repository.saveAndFlush(transaction);
        } catch (DataIntegrityViolationException duplicate) {
            // A concurrent retry with the same key already inserted the row: return it.
            var existing = repository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                return existing.get();
            }
            throw duplicate;
        }
        boolean debitSucceeded = false;
        boolean creditSucceeded = false;
        try {
            accountClient.debit(source.id(), request.amount());
            debitSucceeded = true;
            accountClient.credit(destination.id(), request.amount());
            creditSucceeded = true;
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction.setFailureReason(null);
            transaction = repository.saveAndFlush(transaction);
        } catch (RuntimeException failure) {
            String reason = meaningfulMessage(failure);
            if (debitSucceeded && !creditSucceeded) {
                try {
                    accountClient.credit(source.id(), request.amount());
                } catch (RuntimeException compensationFailure) {
                    log.error("Transfer {} failed and source-account compensation also failed", transaction.getId(), compensationFailure);
                    reason = reason + "; source refund failed: " + meaningfulMessage(compensationFailure);
                }
            }
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(truncate(reason, 1000));
            try {
                transaction = repository.saveAndFlush(transaction);
            } catch (RuntimeException persistenceFailure) {
                log.error("Unable to persist FAILED state for transaction {}", transaction.getId(), persistenceFailure);
                throw new TransferFailedException(transaction.getId(), HttpStatus.SERVICE_UNAVAILABLE,
                        "Transfer failed and its final status could not be saved", persistenceFailure);
            }
            throw new TransferFailedException(transaction.getId(), statusFor(failure), reason, failure);
        }

        notifyBestEffort(source, destination, transaction);
        return transaction;
    }

    public List<Transaction> getAll() {
        return repository.findAll(PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "transactionDate"))).getContent();
    }

    public Transaction getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ServiceException(HttpStatus.NOT_FOUND, "Transaction " + id + " was not found"));
    }

    public List<Transaction> getForAccount(Long accountId) {
        return repository.findBySourceAccountIdOrDestinationAccountId(accountId, accountId, PageRequest.of(0, 100));
    }

    private AccountResponse requireActiveAccount(Long id) {
        try {
            AccountResponse account = accountClient.getAccount(id);
            if (account == null || account.id() == null) {
                throw new ServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Account service returned an invalid response for account " + id);
            }
            if (account.status() == null || !"ACTIVE".equalsIgnoreCase(account.status())) {
                throw new ServiceException(HttpStatus.CONFLICT, "Account " + id + " is not ACTIVE");
            }
            return account;
        } catch (RestClientResponseException exception) {
            throw new ServiceException(statusFor(exception),
                    exception.getStatusCode().value() == 404
                            ? "Account " + id + " was not found"
                            : "Could not validate account " + id + ": " + meaningfulMessage(exception), exception);
        } catch (ResourceAccessException exception) {
            throw new ServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Account service is unavailable while validating account " + id, exception);
        }
    }

    private void notifyBestEffort(AccountResponse source, AccountResponse destination, Transaction transaction) {
        String sourceMessage = "Transfer " + transaction.getId() + " of " + transaction.getAmount()
                + " to account " + destination.accountNumber() + " completed";
        String destinationMessage = "Transfer " + transaction.getId() + " of " + transaction.getAmount()
                + " from account " + source.accountNumber() + " completed";
        sendNotification(source.customerId(), sourceMessage, transaction.getId());
        sendNotification(destination.customerId(), destinationMessage, transaction.getId());
    }

    private void sendNotification(Long customerId, String message, Long transactionId) {
        try {
            notificationClient.sendTransferCompleted(customerId, message);
        } catch (RuntimeException exception) {
            log.warn("Notification delivery failed for completed transaction {} and customer {}: {}",
                    transactionId, customerId, meaningfulMessage(exception));
        }
    }

    private HttpStatus statusFor(RuntimeException failure) {
        if (failure instanceof ServiceException serviceException) {
            return serviceException.getStatus();
        }
        if (failure instanceof RestClientResponseException responseException) {
            int status = responseException.getStatusCode().value();
            if (status == 404) return HttpStatus.NOT_FOUND;
            if (status == 409) return HttpStatus.CONFLICT;
            if (status == 422 || (status >= 400 && status < 500)) return HttpStatus.UNPROCESSABLE_ENTITY;
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        if (failure instanceof ResourceAccessException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.SERVICE_UNAVAILABLE;
    }

    private String meaningfulMessage(Throwable failure) {
        if (failure instanceof RestClientResponseException responseException) {
            return "Downstream request failed with HTTP " + responseException.getStatusCode().value();
        }
        return failure.getClass().getSimpleName();
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
