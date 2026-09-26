package com.policypulse.customer.graphql;

import com.policypulse.customer.domain.CustomerStatus;
import com.policypulse.customer.dto.CustomerResponse;
import com.policypulse.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.when;

@GraphQlTest(CustomerGraphqlController.class)
class CustomerGraphqlControllerTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private CustomerService customerService;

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