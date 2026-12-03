package tn.isetkebili.account.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.isetkebili.account.dto.AccountAmountRequest;
import tn.isetkebili.account.dto.CreateAccountRequest;
import tn.isetkebili.account.model.Account;
import tn.isetkebili.account.model.AccountStatus;
import tn.isetkebili.account.service.AccountService;

import java.net.URI;
import java.util.List;

@RestController
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/api/accounts")
    public ResponseEntity<Account> create(@Valid @RequestBody CreateAccountRequest request) {
        Account created = accountService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/api/accounts")
    public List<Account> findAll() {
        return accountService.findAll();
    }

    @GetMapping("/api/accounts/{id}")
    public Account findById(@PathVariable Long id) {
        return accountService.findById(id);
    }

    @GetMapping("/api/accounts/customer/{customerId}")
    public List<Account> findByCustomerId(@PathVariable Long customerId) {
        return accountService.findByCustomerId(customerId);
    }

    @PatchMapping("/api/accounts/{id}/status")
    public Account updateStatus(@PathVariable Long id, @RequestParam AccountStatus status) {
        return accountService.updateStatus(id, status);
    }

    @PostMapping("/internal/accounts/{id}/debit")
    public Account debit(@PathVariable Long id, @Valid @RequestBody AccountAmountRequest request) {
        return accountService.debit(id, request.amount());
    }

    @PostMapping("/internal/accounts/{id}/credit")
    public Account credit(@PathVariable Long id, @Valid @RequestBody AccountAmountRequest request) {
        return accountService.credit(id, request.amount());
    }
}
