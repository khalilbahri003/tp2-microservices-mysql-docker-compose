package tn.isetkebili.account.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.isetkebili.account.model.Account;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findAllByCustomerId(Long customerId);
}
