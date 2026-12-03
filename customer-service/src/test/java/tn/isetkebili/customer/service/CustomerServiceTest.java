package tn.isetkebili.customer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.isetkebili.customer.dto.CustomerRequest;
import tn.isetkebili.customer.entity.Customer;
import tn.isetkebili.customer.exception.CustomerNotFoundException;
import tn.isetkebili.customer.exception.DuplicateEmailException;
import tn.isetkebili.customer.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository);
    }

    @Test
    void createNormalizesEmailAndTrimsNames() {
        CustomerRequest request = new CustomerRequest(" Ada ", " Lovelace ", "ADA@example.com", null);
        when(customerRepository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer created = customerService.create(request);

        assertEquals("Ada", created.getFirstName());
        assertEquals("Lovelace", created.getLastName());
        assertEquals("ada@example.com", created.getEmail());
        assertEquals(null, created.getPhone());
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void createRejectsAnAlreadyRegisteredEmail() {
        Customer existing = new Customer("Ada", "Lovelace", "ada@example.com", null);
        existing.setId(3L);
        when(customerRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existing));

        assertThrows(DuplicateEmailException.class, () -> customerService.create(
                new CustomerRequest("Another", "Customer", "ada@example.com", null)));
    }

    @Test
    void findByIdThrowsWhenCustomerDoesNotExist() {
        when(customerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> customerService.findById(42L));
    }
}
