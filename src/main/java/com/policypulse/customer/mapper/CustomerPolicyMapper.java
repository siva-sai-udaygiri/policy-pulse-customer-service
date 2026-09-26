package com.policypulse.customer.mapper;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.domain.CustomerPolicy;
import com.policypulse.customer.dto.CustomerPolicyResponse;
import com.policypulse.customer.dto.LinkPolicyInput;
import org.springframework.stereotype.Component;

@Component
public class CustomerPolicyMapper {

    public CustomerPolicy toEntity(
            Customer customer,
            LinkPolicyInput input) {

        CustomerPolicy customerPolicy = new CustomerPolicy();

        customerPolicy.setCustomer(customer);
        customerPolicy.setPolicyId(input.policyId());
        customerPolicy.setRelationshipType(input.relationshipType());

        return customerPolicy;
    }

    public CustomerPolicyResponse toResponse(
            CustomerPolicy customerPolicy) {

        return new CustomerPolicyResponse(
                customerPolicy.getId(),
                customerPolicy.getPolicyId(),
                customerPolicy.getRelationshipType(),
                customerPolicy.getCreatedAt()
        );
    }
}