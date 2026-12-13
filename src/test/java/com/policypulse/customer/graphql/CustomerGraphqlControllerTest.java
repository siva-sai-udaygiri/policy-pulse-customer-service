package com.policypulse.customer.graphql;

import com.policypulse.customer.domain.CustomerStatus;
import com.policypulse.customer.dto.CustomerResponse;
import com.policypulse.customer.dto.CustomerPreferenceResponse;
import com.policypulse.customer.domain.PreferredLanguage;
import com.policypulse.customer.exception.PolicyServiceUnavailableException;
import com.policypulse.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.List;
import java.util.Map;
import java.time.OffsetDateTime;

import static org.mockito.Mockito.when;

@GraphQlTest(CustomerGraphqlController.class)
@org.springframework.context.annotation.Import(com.policypulse.customer.security.MethodSecurityConfiguration.class)
@org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
class CustomerGraphqlControllerTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void notificationQueryReturnsMultipleCustomersAndNullablePreferences() {
        var first = new CustomerResponse(1L, "C1", "First", "Customer", "first@example.com", "123",
                CustomerStatus.ACTIVE, null, null);
        var second = new CustomerResponse(2L, "C2", "Second", "Customer", "second@example.com", null,
                CustomerStatus.ACTIVE, null, null);
        when(customerService.getCustomersByPolicyId(88L)).thenReturn(List.of(first, second));
        when(customerService.getPreferencesForCustomers(List.of(1L, 2L))).thenReturn(Map.of(1L,
                new CustomerPreferenceResponse(1L, true, false, PreferredLanguage.ENGLISH,
                        OffsetDateTime.now(), OffsetDateTime.now())));

        graphQlTester.document("""
                query($policyId: ID!) {
                    customersByPolicyId(policyId: $policyId) {
                        id email phoneNumber preferences { emailNotifications smsNotifications }
                    }
                }
                """).variable("policyId", "88").execute()
                .path("customersByPolicyId").entityList(Object.class).hasSize(2)
                .path("customersByPolicyId[0].preferences.emailNotifications").entity(Boolean.class).isEqualTo(true)
                .path("customersByPolicyId[1].preferences").valueIsNull();
    }

    @Test
    void upstreamFailureHasStableGraphqlErrorCode() {
        when(customerService.getCustomer(1L)).thenThrow(new PolicyServiceUnavailableException());
        graphQlTester.document("{ customer(id:1) { id } }").execute().errors()
                .expect(error -> "UPSTREAM_UNAVAILABLE".equals(error.getExtensions().get("code"))).verify();
    }

    @Test
    void customer_shouldReturnCustomer() {

        CustomerResponse response =
                new CustomerResponse(
                        1L,
                        "CUST-1001",
                        "John",
                        "Doe",
                        "john.doe@example.com",
                        "5105551234",
                        CustomerStatus.ACTIVE,
                        null,
                        null
                );

        when(customerService.getCustomer(1L))
                .thenReturn(response);

        graphQlTester.document("""
                query {
                    customer(id: 1) {
                        id
                        customerNumber
                        firstName
                        lastName
                        email
                        status
                    }
                }
                """)
                .execute()
                .path("customer.id")
                .entity(String.class)
                .isEqualTo("1")
                .path("customer.customerNumber")
                .entity(String.class)
                .isEqualTo("CUST-1001")
                .path("customer.firstName")
                .entity(String.class)
                .isEqualTo("John")
                .path("customer.status")
                .entity(String.class)
                .isEqualTo("ACTIVE");
    }
}
