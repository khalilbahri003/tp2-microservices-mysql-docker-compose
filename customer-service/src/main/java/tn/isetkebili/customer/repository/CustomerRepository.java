package tn.isetkebili.customer.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.isetkebili.customer.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);
}
