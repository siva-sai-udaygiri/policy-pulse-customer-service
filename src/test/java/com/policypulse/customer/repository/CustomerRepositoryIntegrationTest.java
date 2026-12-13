package com.policypulse.customer.repository;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.domain.CustomerStatus;
import com.policypulse.customer.domain.CustomerPolicy;
import com.policypulse.customer.domain.RelationshipType;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@DataJpaTest
class CustomerRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CustomerPolicyRepository customerPolicyRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void policyLookupReturnsAllLinkedCustomersWithContactsFetched() {
        for (int number = 1; number <= 2; number++) {
            Customer customer = new Customer();
            customer.setCustomerNumber("LINKED-" + number);
            customer.setFirstName("Linked");
            customer.setLastName("Customer");
            customer.setEmail("linked" + number + "@example.com");
            customer.setStatus(CustomerStatus.ACTIVE);
            customerRepository.save(customer);
            CustomerPolicy relationship = new CustomerPolicy();
            relationship.setCustomer(customer);
            relationship.setPolicyId(88L);
            relationship.setRelationshipType(RelationshipType.PRIMARY_HOLDER);
            customerPolicyRepository.save(relationship);
        }
        entityManager.flush();
        entityManager.clear();

        var relationships = customerPolicyRepository.findByPolicyId(88L);

        assertEquals(2, relationships.size());
        relationships.forEach(relationship -> assertTrue(Hibernate.isInitialized(relationship.getCustomer())));
    }

    @Test
    void shouldSaveAndFindCustomerByCustomerNumber() {

        Customer customer = new Customer();
        customer.setCustomerNumber("CUST-2001");
        customer.setFirstName("Sai");
        customer.setLastName("Uday");
        customer.setEmail("sai2001@example.com");
        customer.setPhoneNumber("5105552222");
        customer.setStatus(CustomerStatus.ACTIVE);

        customerRepository.save(customer);

        var result =
                customerRepository.findByCustomerNumber("CUST-2001");

        assertTrue(result.isPresent());
        assertEquals("Sai", result.get().getFirstName());
        assertEquals(CustomerStatus.ACTIVE, result.get().getStatus());
    }
}
