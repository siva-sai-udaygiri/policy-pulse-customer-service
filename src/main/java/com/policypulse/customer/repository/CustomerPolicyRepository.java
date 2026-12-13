package com.policypulse.customer.repository;

import com.policypulse.customer.domain.CustomerPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface CustomerPolicyRepository
        extends JpaRepository<CustomerPolicy, Long> {

    List<CustomerPolicy> findByCustomerId(Long customerId);

    boolean existsByCustomerIdAndPolicyId(
            Long customerId,
            Long policyId
    );
    List<CustomerPolicy> findByCustomerIdIn(List<Long> customerIds);
    @EntityGraph(attributePaths = "customer")
    List<CustomerPolicy> findByPolicyId(Long policyId);
}
