package com.qualisys.e_permit.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);

    private final WebClient webClient;

    public PaymentClient(WebClient paymentWebClient) {
        this.webClient = paymentWebClient;
    }

    @Retry(name = "payment")
    @CircuitBreaker(name = "payment", fallbackMethod = "paymentFallback")
    public String callPayment(String tenantId, String applicantName) {
        log.info("[TENANT:{}] Calling /pay — applicant='{}'", tenantId, applicantName);
        String result = webClient.post()
                .uri("/pay")
                .header("X-Tenant-ID", tenantId)
                .bodyValue(Map.of("applicant", applicantName, "tenant", tenantId))
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError, resp ->
                        resp.bodyToMono(String.class).flatMap(body -> {
                            log.error("[TENANT:{}] /pay responded {} — body: {}", tenantId, resp.statusCode(), body);
                            return Mono.error(new WebClientResponseException(
                                    resp.statusCode().value(), "Payment gateway error", null, body.getBytes(), null));
                        }))
                .onStatus(HttpStatusCode::is4xxClientError, resp ->
                        resp.bodyToMono(String.class).flatMap(body -> {
                            log.error("[TENANT:{}] /pay bad request {} — body: {}", tenantId, resp.statusCode(), body);
                            return Mono.error(new WebClientResponseException(
                                    resp.statusCode().value(), "Payment bad request", null, body.getBytes(), null));
                        }))
                .bodyToMono(Map.class)
                .map(body -> {
                    Object txId = body.get("transactionId");
                    if (txId == null) {
                        log.error("[TENANT:{}] /pay response missing transactionId — body: {}", tenantId, body);
                        throw new PaymentException("Payment response missing transactionId", null);
                    }
                    return txId.toString();
                })
                .block();
        log.info("[TENANT:{}] /pay succeeded — transactionId='{}'", tenantId, result);
        return result;
    }

    public String paymentFallback(String tenantId, String applicantName, Throwable t) {
        log.error("[TENANT:{}] Payment fallback triggered for applicant='{}' — cause: {}",
                tenantId, applicantName, t.getMessage());
        throw new PaymentException("Payment unavailable for tenant '" + tenantId + "': " + t.getMessage(), t);
    }
}
