package com.policypulse.customer.mapper;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.dto.CreateCustomerInput;
import com.policypulse.customer.dto.CustomerResponse;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public Customer toEntity(CreateCustomerInput input) {
        Customer customer = new Customer();

        customer.setCustomerNumber(input.customerNumber());
        customer.setFirstName(input.firstName());
        customer.setLastName(input.lastName());
        customer.setEmail(input.email());
        customer.setPhoneNumber(input.phoneNumber());
        customer.setStatus(input.status());

        return customer;
    }

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getCustomerNumber(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getStatus(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}