package tn.isetkebili.account.service;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.isetkebili.account.exception.CustomerNotFoundException;
import tn.isetkebili.account.exception.CustomerServiceUnavailableException;

@Component
public class CustomerLookupClient {
    private final RestClient restClient;

    public CustomerLookupClient(RestClient customerRestClient) {
        this.restClient = customerRestClient;
    }

    public void verifyExists(Long customerId) {
        try {
            restClient.get()
                    .uri("/api/customers/{id}", customerId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new CustomerNotFoundException(customerId);
        } catch (RestClientException exception) {
            throw new CustomerServiceUnavailableException(
                    "Customer Service could not verify customer " + customerId, exception);
        }
    }
}
