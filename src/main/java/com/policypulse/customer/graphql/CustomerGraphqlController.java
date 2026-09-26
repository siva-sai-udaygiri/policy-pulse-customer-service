package com.policypulse.customer.graphql;

import com.policypulse.customer.domain.CustomerStatus;
import com.policypulse.customer.dto.*;
import com.policypulse.customer.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class CustomerGraphqlController {

    private final CustomerService customerService;

    public CustomerGraphqlController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @MutationMapping
    public CustomerResponse createCustomer(
            @Argument @Valid CreateCustomerInput input) {

        return customerService.createCustomer(input);
    }
    @QueryMapping
    public CustomerResponse customer(@Argument Long id) {
        return customerService.getCustomer(id);
    }

    @MutationMapping
    public CustomerResponse updateCustomer(
            @Argument Long id,
            @Argument @Valid UpdateCustomerInput input) {

        return customerService.updateCustomer(id, input);
    }
    @MutationMapping
    public boolean deleteCustomer(@Argument Long id) {
        return customerService.deleteCustomer(id);
    }
    @MutationMapping
    public CustomerPolicyResponse linkPolicyToCustomer(
            @Argument Long customerId,
            @Argument @Valid LinkPolicyInput input) {

        return customerService.linkPolicyToCustomer(customerId, input);
    }

    @BatchMapping(typeName = "Customer", field = "policies")
    public Map<CustomerResponse, List<CustomerPolicyResponse>> policies(
            List<CustomerResponse> customers) {

        List<Long> customerIds = customers.stream()
                .map(CustomerResponse::id)
                .toList();

        Map<Long, List<CustomerPolicyResponse>> policiesByCustomerId =
                customerService.getPoliciesForCustomers(customerIds);

        return customers.stream()
                .collect(Collectors.toMap(
                        customer -> customer,
                        customer -> policiesByCustomerId.getOrDefault(
                                customer.id(),
                                List.of()
                        )
                ));
    }
    @QueryMapping
    public CustomerPageResponse customers(
            @Argument Integer page,
            @Argument Integer size,
            @Argument CustomerStatus status,
            @Argument String sortBy,
            @Argument String sortDir) {

        return customerService.getCustomers(
                page,
                size,
                status,
                sortBy,
                sortDir
        );
    }
    @MutationMapping
    public CustomerPreferenceResponse setCustomerPreferences(
            @Argument Long customerId,
            @Argument @Valid CustomerPreferenceInput input) {

        return customerService.setCustomerPreferences(customerId, input);
    }
    @BatchMapping(typeName = "Customer", field = "preferences")
    public Map<CustomerResponse, CustomerPreferenceResponse> preferences(
            List<CustomerResponse> customers) {

        List<Long> customerIds = customers.stream()
                .map(CustomerResponse::id)
                .toList();

        Map<Long, CustomerPreferenceResponse> preferencesByCustomerId =
                customerService.getPreferencesForCustomers(customerIds);

        return customers.stream()
                .filter(customer ->
                        preferencesByCustomerId.containsKey(customer.id()))
                .collect(Collectors.toMap(
                        customer -> customer,
                        customer -> preferencesByCustomerId.get(customer.id())
                ));
    }
}