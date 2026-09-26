package com.policypulse.customer.repository;

import com.policypulse.customer.domain.CustomerPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerPolicyRepository
        extends JpaRepository<CustomerPolicy, Long> {

    List<CustomerPolicy> findByCustomerId(Long customerId);

    boolean existsByCustomerIdAndPolicyId(
            Long customerId,
            Long policyId
    );
    List<CustomerPolicy> findByCustomerIdIn(List<Long> customerIds);
}