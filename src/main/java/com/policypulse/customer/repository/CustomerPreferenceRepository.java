package com.policypulse.customer.repository;

import com.policypulse.customer.domain.CustomerPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerPreferenceRepository
        extends JpaRepository<CustomerPreference, Long> {

    Optional<CustomerPreference> findByCustomerId(Long customerId);

    boolean existsByCustomerId(Long customerId);
    List<CustomerPreference> findByCustomerIdIn(List<Long> customerIds);
}