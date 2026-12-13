package com.policypulse.customer.security;

import java.net.URI;
import java.net.http.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(classes=SecurityHttpTest.TestApplication.class, webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties={"management.server.port=0","server.shutdown=immediate"})
class SecurityHttpTest {
    static final TestIdentity identity=new TestIdentity();
    static final String INTERNAL_TOKEN=UUID.randomUUID().toString();
    static final String WEBHOOK_SECRET=UUID.randomUUID().toString();
    @Configuration(proxyBeanMethods=false)
    @EnableAutoConfiguration(excludeName={"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration","org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration","org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"})
    @Import({SecurityConfiguration.class,com.policypulse.customer.graphql.CustomerGraphqlController.class,com.policypulse.customer.exception.GraphqlExceptionHandler.class})
    static class TestApplication {}
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.issuer",()->TestIdentity.ISSUER);
        registry.add("security.jwt.jwk-set-uri",identity::jwks);
        registry.add("policy-pulse.intelligence.token",()->INTERNAL_TOKEN);
        registry.add("billing.gateway.stripe.webhook-secret",()->WEBHOOK_SECRET);
    }
    @LocalServerPort int port;
    @org.springframework.beans.factory.annotation.Value("${local.management.port}") int managementPort;
    @MockitoBean com.policypulse.customer.service.CustomerService customers;
    final HttpClient http=HttpClient.newBuilder().build();
    HttpResponse<String> send(String method,String path,String token,String body) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path))
                .header("Content-Type","application/json");
        if(token!=null) request.header("Authorization","Bearer "+token);
        return http.send(request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test void monitoringClientCanScrapeMetricsButCannotAccessBusinessOrOtherManagementEndpoints() throws Exception {
        String token=identity.machine("policy-pulse-monitoring","SERVICE_METRICS_READ");
        var metricsRequest=HttpRequest.newBuilder(URI.create("http://localhost:"+managementPort+"/actuator/prometheus"))
                .header("Authorization","Bearer "+token).build();
        var metrics=http.send(metricsRequest,HttpResponse.BodyHandlers.ofString());
        assertEquals(200,metrics.statusCode(),metrics.body()); assertTrue(metrics.body().contains("jvm_memory_used_bytes"));
        var infoRequest=HttpRequest.newBuilder(URI.create("http://localhost:"+managementPort+"/actuator/info"))
                .header("Authorization","Bearer "+token).build();
        assertEquals(403,http.send(infoRequest,HttpResponse.BodyHandlers.ofString()).statusCode());
        var business=send("POST","/graphql",token,"{\"query\":\"{ customers(page:0,size:1) { totalElements } }\"}");
        assertEquals(200,business.statusCode()); assertTrue(business.body().contains("FORBIDDEN"),business.body());
        verifyNoInteractions(customers);
    }
    @Test void missingJwtIs401() throws Exception { assertEquals(401,send("POST","/graphql",null,"{\"query\":\"{ customer(id:2) { id } }\"}").statusCode()); }
    @Test void malformedJwtIs401() throws Exception { assertEquals(401,send("POST","/graphql","not-a-jwt","{\"query\":\"{ customer(id:2) { id } }\"}").statusCode()); }
    @Test void expiredJwtIs401() throws Exception {
        assertEquals(401,send("POST","/graphql",identity.token("customer-service",TestIdentity.ISSUER,"policy-pulse-ui","ADMIN",-120,identity.key),"{\"query\":\"{ customer(id:2) { id } }\"}").statusCode());
    }
    @Test void wrongIssuerAndAudienceAre401() throws Exception {
        assertEquals(401,send("POST","/graphql",identity.token("wrong",TestIdentity.ISSUER,"policy-pulse-ui","ADMIN",300,identity.key),"{\"query\":\"{ customer(id:2) { id } }\"}").statusCode());
        assertEquals(401,send("POST","/graphql",identity.token("customer-service","https://other-issuer.test","policy-pulse-ui","ADMIN",300,identity.key),"{\"query\":\"{ customer(id:2) { id } }\"}").statusCode());
    }
    @Test void invalidSignatureIs401() throws Exception {
        var other=new com.nimbusds.jose.jwk.gen.RSAKeyGenerator(2048).generate();
        assertEquals(401,send("POST","/graphql",identity.token("customer-service",TestIdentity.ISSUER,"policy-pulse-ui","ADMIN",300,other),"{\"query\":\"{ customer(id:2) { id } }\"}").statusCode());
    }
    @Test void validReadOnlyJwtCanRead() throws Exception {
        var response=send("POST","/graphql",identity.token("READ_ONLY"),"{\"query\":\"{ customer(id:2) { id } }\"}");
        assertEquals(200,response.statusCode(),response.body());
        assertFalse(response.body().contains("errors"),response.body());
    }
    @Test void unassignedUserCannotGuessAnotherCustomersId() throws Exception {
        var response=send("POST","/graphql",identity.token(""),"{\"query\":\"{ customer(id:2) { id } }\"}");
        assertEquals(200,response.statusCode()); assertTrue(response.body().contains("FORBIDDEN"),response.body());
        verifyNoInteractions(customers);
    }
    @Test void roleFromUntrustedClientDoesNotGrantStaffAccess() throws Exception {
        var response=send("POST","/graphql",identity.machine("unrelated-client","ADMIN"),"{\"query\":\"{ customer(id:2) { id } }\"}");
        assertTrue(response.body().contains("FORBIDDEN"),response.body());
    }

    @Test void graphqlAuthorizesEachOperationIncludingAliasesAndOtherCustomerIds() throws Exception {
        String body="{\"query\":\"mutation { other: deleteCustomer(id:999) }\"}";
        var denied=send("POST","/graphql",identity.token("READ_ONLY"),body);
        assertEquals(200,denied.statusCode()); assertTrue(denied.body().contains("FORBIDDEN"),denied.body());
        verifyNoInteractions(customers);
        var allowed=send("POST","/graphql",identity.token("ADMIN"),body);
        assertEquals(200,allowed.statusCode()); assertFalse(allowed.body().contains("errors"),allowed.body());
        verify(customers).deleteCustomer(999L);
    }
    @Test void notificationMachineCanResolveRecipientsButCannotReadArbitraryCustomersOrMutate() throws Exception {
        String token=identity.machine("policy-pulse-notification","SERVICE_CUSTOMER_READ");
        when(customers.getCustomersByPolicyId(2L)).thenReturn(java.util.List.of());
        var recipients=send("POST","/graphql",token,"{\"query\":\"{ customersByPolicyId(policyId:2) { id } }\"}");
        assertFalse(recipients.body().contains("errors"),recipients.body());
        assertTrue(send("POST","/graphql",token,"{\"query\":\"{ customer(id:2) { id } }\"}").body().contains("FORBIDDEN"));
        assertTrue(send("POST","/graphql",token,"{\"query\":\"mutation { deleteCustomer(id:2) }\"}").body().contains("FORBIDDEN"));
    }

}
