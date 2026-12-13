package com.policypulse.customer.client;

import com.policypulse.customer.exception.PolicyNotFoundException;
import com.policypulse.customer.exception.PolicyServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PolicyServiceClientTest {
    @Test
    void resolvesTheExistingPolicyRestEndpoint() {
        AtomicReference<String> path = new AtomicReference<>();
        PolicyServiceClient client = new PolicyServiceClient(WebClient.builder().exchangeFunction(request -> {
            assertEquals("Bearer test-machine-token", request.headers().getFirst("Authorization"));
            path.set(request.url().toString());
            return response(HttpStatus.OK, "{\"id\":42,\"holderName\":\"Customer\"}");
        }), tokens(), "http://policy:8080", Duration.ofSeconds(1));

        assertDoesNotThrow(() -> client.requirePolicy(42L));
        assertEquals("http://policy:8080/api/policies/42", path.get());
    }

    @Test
    void distinguishesNotFoundFromOutage() {
        assertThrows(PolicyNotFoundException.class,
                () -> client(response(HttpStatus.NOT_FOUND, "{}")).requirePolicy(42L));
        assertThrows(PolicyServiceUnavailableException.class,
                () -> client(response(HttpStatus.SERVICE_UNAVAILABLE, "{}")).requirePolicy(42L));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"id\":99}", "not-json", ""})
    void rejectsMalformedOrMismatchedSuccessResponses(String body) {
        assertThrows(PolicyServiceUnavailableException.class,
                () -> client(response(HttpStatus.OK, body)).requirePolicy(42L));
    }

    @Test
    void timeoutIsBoundedAndReportedAsUnavailable() {
        var client = new PolicyServiceClient(WebClient.builder().exchangeFunction(request -> Mono.never()),
                tokens(), "http://policy:8080", Duration.ofMillis(30));
        assertTimeoutPreemptively(Duration.ofSeconds(2), () ->
                assertThrows(PolicyServiceUnavailableException.class, () -> client.requirePolicy(42L)));
    }

    @Test
    void transportFailuresAreReportedAsUnavailable() {
        assertThrows(PolicyServiceUnavailableException.class,
                () -> client(Mono.error(new IllegalStateException("Connection refused"))).requirePolicy(42L));
    }

    @Test
    void tokenAcquisitionFailureIsReportedAsUnavailableWithoutSendingPolicyRequest() {
        var tokens = tokens();
        var failure = new IllegalStateException("Service authentication unavailable");
        org.mockito.Mockito.when(tokens.accessToken()).thenThrow(failure);
        var policyRequestSent = new java.util.concurrent.atomic.AtomicBoolean();
        var client = new PolicyServiceClient(WebClient.builder().exchangeFunction(request -> {
            policyRequestSent.set(true);
            return response(HttpStatus.OK, "{\"id\":42}");
        }), tokens, "http://policy:8080", Duration.ofSeconds(1));

        var error = assertThrows(PolicyServiceUnavailableException.class, () -> client.requirePolicy(42L));

        assertSame(failure, error.getCause());
        assertFalse(policyRequestSent.get(), "A token failure must not send an unauthenticated request");
    }

    @Test
    void tokenAcquisitionIsIncludedInThePolicyClientDeadline() {
        var tokens = tokens();
        var release = new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.when(tokens.accessToken()).thenAnswer(call -> {
            try { release.await(5, java.util.concurrent.TimeUnit.SECONDS); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            return "test-machine-token";
        });
        var policyRequestSent = new java.util.concurrent.atomic.AtomicBoolean();
        var client = new PolicyServiceClient(WebClient.builder().exchangeFunction(request -> {
            policyRequestSent.set(true);
            return response(HttpStatus.OK, "{\"id\":42}");
        }), tokens, "http://policy:8080", Duration.ofMillis(30));
        try {
            assertTimeoutPreemptively(Duration.ofSeconds(2), () ->
                    assertThrows(PolicyServiceUnavailableException.class, () -> client.requirePolicy(42L)));
            assertFalse(policyRequestSent.get());
        } finally { release.countDown(); }
    }

    private PolicyServiceClient client(Mono<ClientResponse> response) {
        return new PolicyServiceClient(WebClient.builder().exchangeFunction(request -> response),
                tokens(), "http://policy:8080", Duration.ofSeconds(1));
    }

    private Mono<ClientResponse> response(HttpStatus status, String body) {
        return Mono.just(ClientResponse.create(status).header("Content-Type", "application/json").body(body).build());
    }
    private com.policypulse.customer.security.ServiceTokenProvider tokens() {
        var tokens=org.mockito.Mockito.mock(com.policypulse.customer.security.ServiceTokenProvider.class);
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn("test-machine-token"); return tokens;
    }
}
