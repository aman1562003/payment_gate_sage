package com.example.orchestrator_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient accountWebClient(@Value("${account-service.base-url}") String accountServiceUrl) {
        return WebClient.builder()
                .baseUrl(accountServiceUrl)
                .build();
    }

    @Bean
    public WebClient riskWebClient(@Value("${risk-service.base-url}") String riskServiceUrl) {
        return WebClient.builder()
                .baseUrl(riskServiceUrl)
                .build();
    }

    @Bean
    public WebClient paymentWebClient(@Value("${payment-service.base-url}") String paymentServiceUrl) {
        return WebClient.builder()
                .baseUrl(paymentServiceUrl)
                .build();
    }

    @Bean
    public WebClient ledgerWebClient(@Value("${ledger-service.base-url}") String ledgerServiceUrl) {
        return WebClient.builder()
                .baseUrl(ledgerServiceUrl)
                .build();
    }

    @Bean
    public WebClient userWebClient(@Value("${user-service.base-url}") String Userurl) {
        return WebClient.builder().baseUrl(Userurl).build();
    }
}
