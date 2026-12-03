package tn.isetkebili.transaction.exception;

import org.springframework.http.HttpStatus;

public class TransferFailedException extends RuntimeException {
    private final Long transactionId;
    private final HttpStatus status;

    public TransferFailedException(Long transactionId, HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.transactionId = transactionId;
        this.status = status;
    }

    public Long getTransactionId() { return transactionId; }
    public HttpStatus getStatus() { return status; }
}
