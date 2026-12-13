package com.policypulse.customer.client;

import com.policypulse.customer.exception.PolicyNotFoundException;
import com.policypulse.customer.exception.PolicyServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/** HTTP boundary for policy ownership; no access to the Policy database. */
@Component
public class PolicyServiceClient {
    private final WebClient webClient;
    private final Duration timeout;
    private final com.policypulse.customer.security.ServiceTokenProvider tokens;

    public PolicyServiceClient(WebClient.Builder builder, com.policypulse.customer.security.ServiceTokenProvider tokens,
                               @Value("${clients.policy.base-url:http://localhost:8080}") String baseUrl,
                               @Value("${clients.policy.timeout:PT3S}") Duration timeout) {
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("Policy client timeout must be positive");
        }
        this.webClient = builder.baseUrl(baseUrl).build();
        this.timeout = timeout;
        this.tokens = tokens;
    }

    public void requirePolicy(Long policyId) {
        if (policyId == null || policyId <= 0) {
            throw new IllegalArgumentException("policyId must be positive");
        }
        // This service uses MVC/JPA. The bounded wait belongs at this synchronous boundary.
        Mono.fromCallable(tokens::accessToken)
                .subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic())
                .flatMap(token -> webClient.get().uri("/api/policies/{id}", policyId)
                .headers(headers -> headers.setBearerAuth(token))
                .exchangeToMono(response -> {
                    if (response.statusCode().value() == 404) {
                        return response.releaseBody().then(Mono.<PolicyLookupResponse>error(
                                new PolicyNotFoundException(policyId)));
                    }
                    if (!response.statusCode().is2xxSuccessful()) {
                        return response.releaseBody().then(Mono.<PolicyLookupResponse>error(
                                new PolicyServiceUnavailableException()));
                    }
                    return response.bodyToMono(PolicyLookupResponse.class)
                            .filter(policy -> policyId.equals(policy.id()))
                            .switchIfEmpty(Mono.error(new PolicyServiceUnavailableException()));
                }))
                .timeout(timeout)
                .onErrorMap(error -> !(error instanceof PolicyNotFoundException)
                                && !(error instanceof PolicyServiceUnavailableException),
                        error -> new PolicyServiceUnavailableException(error))
                .block();
    }

    public record PolicyLookupResponse(Long id) {}
}
