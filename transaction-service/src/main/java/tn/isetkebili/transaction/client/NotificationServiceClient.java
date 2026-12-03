package tn.isetkebili.transaction.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationServiceClient {
    private final RestClient restClient;

    public NotificationServiceClient(@Qualifier("notificationRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public void sendTransferCompleted(Long customerId, String message) {
        if (customerId == null) {
            return;
        }
        restClient.post()
                .uri("/api/notifications")
                .body(Map.of("customerId", customerId, "message", message, "type", "TRANSFER_COMPLETED"))
                .retrieve()
                .toBodilessEntity();
    }
}
