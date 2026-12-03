package tn.isetkebili.account.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.isetkebili.account.dto.CreateAccountRequest;
import tn.isetkebili.account.exception.AccountConflictException;
import tn.isetkebili.account.model.Account;
import tn.isetkebili.account.model.AccountStatus;
import tn.isetkebili.account.repository.AccountRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private CustomerLookupClient customerLookupClient;

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, customerLookupClient);
    }

    @Test
    void createVerifiesCustomerAndAlwaysStartsActive() {
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account created = accountService.create(new CreateAccountRequest("ACC-1", 42L, new BigDecimal("500.000")));

        verify(customerLookupClient).verifyExists(42L);
        assertEquals(AccountStatus.ACTIVE, created.getStatus());
        assertEquals(new BigDecimal("500.000"), created.getBalance());
    }

    @Test
    void debitSubtractsAmountFromActiveAccount() {
        Account account = new Account("ACC-1", 42L, new BigDecimal("500.000"));
        when(accountRepository.findById(7L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        Account updated = accountService.debit(7L, new BigDecimal("250.000"));

        assertEquals(new BigDecimal("250.000"), updated.getBalance());
    }

    @Test
    void debitRejectsOverdraft() {
        Account account = new Account("ACC-1", 42L, new BigDecimal("100.000"));
        when(accountRepository.findById(7L)).thenReturn(Optional.of(account));

        assertThrows(AccountConflictException.class,
                () -> accountService.debit(7L, new BigDecimal("100.001")));
    }

    @Test
    void blockedAccountRejectsCredit() {
        Account account = new Account("ACC-1", 42L, new BigDecimal("100.000"));
        account.setStatus(AccountStatus.BLOCKED);
        when(accountRepository.findById(7L)).thenReturn(Optional.of(account));

        assertThrows(AccountConflictException.class,
                () -> accountService.credit(7L, new BigDecimal("1.000")));
    }

    @Test
    void creditAddsAmount() {
        Account account = new Account("ACC-1", 42L, new BigDecimal("100.000"));
        when(accountRepository.findById(7L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        Account updated = accountService.credit(7L, new BigDecimal("25.250"));

        assertEquals(new BigDecimal("125.250"), updated.getBalance());
    }
}
