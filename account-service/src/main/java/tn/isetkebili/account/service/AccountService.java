package tn.isetkebili.account.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.isetkebili.account.dto.CreateAccountRequest;
import tn.isetkebili.account.exception.AccountConflictException;
import tn.isetkebili.account.exception.AccountNotFoundException;
import tn.isetkebili.account.model.Account;
import tn.isetkebili.account.model.AccountStatus;
import tn.isetkebili.account.repository.AccountRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final CustomerLookupClient customerLookupClient;

    public AccountService(AccountRepository accountRepository, CustomerLookupClient customerLookupClient) {
        this.accountRepository = accountRepository;
        this.customerLookupClient = customerLookupClient;
    }

    @Transactional
    public Account create(CreateAccountRequest request) {
        customerLookupClient.verifyExists(request.customerId());
        Account account = new Account(request.accountNumber(), request.customerId(), request.balance());
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public List<Account> findAll() {
        return accountRepository.findAll(PageRequest.of(0, 100)).getContent();
    }

    @Transactional(readOnly = true)
    public Account findById(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Account> findByCustomerId(Long customerId) {
        return accountRepository.findAllByCustomerId(customerId);
    }

    @Transactional
    public Account updateStatus(Long id, AccountStatus status) {
        Account account = getRequired(id);
        account.setStatus(status);
        return accountRepository.save(account);
    }

    @Transactional
    public Account debit(Long id, BigDecimal amount) {
        Account account = getRequired(id);
        requireActive(account);
        requirePositiveAmount(amount);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new AccountConflictException("Insufficient funds for debit");
        }
        account.setBalance(account.getBalance().subtract(amount));
        return accountRepository.save(account);
    }

    @Transactional
    public Account credit(Long id, BigDecimal amount) {
        Account account = getRequired(id);
        requireActive(account);
        requirePositiveAmount(amount);
        account.setBalance(account.getBalance().add(amount));
        return accountRepository.save(account);
    }

    private Account getRequired(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    private void requireActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountConflictException("Account is BLOCKED; balance operations are not allowed");
        }
    }

    private void requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }
}
