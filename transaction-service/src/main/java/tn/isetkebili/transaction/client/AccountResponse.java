package tn.isetkebili.transaction.client;

import java.math.BigDecimal;

public record AccountResponse(Long id, String accountNumber, Long customerId, BigDecimal balance, String status) {
}
