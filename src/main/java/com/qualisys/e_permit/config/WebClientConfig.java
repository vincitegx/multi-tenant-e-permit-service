package com.qualisys.e_permit.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient paymentWebClient(
            @Value("${payment.base-url:http://payment-mock:8080}") String baseUrl) {
        return WebClient.builder().baseUrl(baseUrl).build();
    }
}
