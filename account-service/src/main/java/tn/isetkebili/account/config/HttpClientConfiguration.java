package tn.isetkebili.account.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfiguration {
    @Bean
    RestClient customerRestClient(RestClient.Builder builder,
                                  @Value("${customer.service.url}") String customerServiceUrl) {
        return builder.baseUrl(customerServiceUrl).build();
    }
}
