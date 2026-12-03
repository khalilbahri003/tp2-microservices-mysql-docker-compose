package tn.isetkebili.transaction.client;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AccountServiceClient {
    private final RestClient restClient;

    public AccountServiceClient(@Qualifier("accountRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AccountResponse getAccount(Long id) {
        return restClient.get()
                .uri("/api/accounts/{id}", id)
                .retrieve()
                .body(AccountResponse.class);
    }

    public void debit(Long id, BigDecimal amount) {
        postAmount("/internal/accounts/{id}/debit", id, amount);
    }

    public void credit(Long id, BigDecimal amount) {
        postAmount("/internal/accounts/{id}/credit", id, amount);
    }

    private void postAmount(String path, Long id, BigDecimal amount) {
        restClient.post()
                .uri(path, id)
                .body(Map.of("amount", amount))
                .retrieve()
                .toBodilessEntity();
    }
}
