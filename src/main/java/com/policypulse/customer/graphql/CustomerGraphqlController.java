package com.policypulse.customer.graphql;

import org.springframework.security.access.prepost.PreAuthorize;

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
@PreAuthorize("denyAll()")
public class CustomerGraphqlController {

    private final CustomerService customerService;

    public CustomerGraphqlController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER')")
    public CustomerResponse createCustomer(
            @Argument @Valid CreateCustomerInput input) {

        return customerService.createCustomer(input);
    }
    @QueryMapping
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY') or hasRole('SERVICE_AI_READ')")
    public CustomerResponse customer(@Argument Long id) {
        return customerService.getCustomer(id);
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER')")
    public CustomerResponse updateCustomer(
            @Argument Long id,
            @Argument @Valid UpdateCustomerInput input) {

        return customerService.updateCustomer(id, input);
    }
    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public boolean deleteCustomer(@Argument Long id) {
        return customerService.deleteCustomer(id);
    }
    @MutationMapping
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER')")
    public CustomerPolicyResponse linkPolicyToCustomer(
            @Argument Long customerId,
            @Argument @Valid LinkPolicyInput input) {

        return customerService.linkPolicyToCustomer(customerId, input);
    }

    @BatchMapping(typeName = "Customer", field = "policies")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY')")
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
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY')")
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
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','SUPPORT')")
    public CustomerPreferenceResponse setCustomerPreferences(
            @Argument Long customerId,
            @Argument @Valid CustomerPreferenceInput input) {

        return customerService.setCustomerPreferences(customerId, input);
    }
    @BatchMapping(typeName = "Customer", field = "preferences")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY') or hasAnyRole('SERVICE_AI_READ','SERVICE_CUSTOMER_READ')")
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

    @QueryMapping
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY') or hasRole('SERVICE_CUSTOMER_READ')")
    public List<CustomerResponse> customersByPolicyId(
            @Argument Long policyId) {

        return customerService.getCustomersByPolicyId(policyId);
    }

    @SchemaMapping(typeName = "Customer", field = "customerNumber")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY','SERVICE_CUSTOMER_READ')")
    public String customerNumber(CustomerResponse customer) { return customer.customerNumber(); }

    @SchemaMapping(typeName = "Customer", field = "firstName")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY','SERVICE_CUSTOMER_READ')")
    public String firstName(CustomerResponse customer) { return customer.firstName(); }

    @SchemaMapping(typeName = "Customer", field = "lastName")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY','SERVICE_CUSTOMER_READ')")
    public String lastName(CustomerResponse customer) { return customer.lastName(); }

    @SchemaMapping(typeName = "Customer", field = "email")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY','SERVICE_CUSTOMER_READ')")
    public String email(CustomerResponse customer) { return customer.email(); }

    @SchemaMapping(typeName = "Customer", field = "phoneNumber")
    @PreAuthorize("hasAnyRole('ADMIN','POLICY_MANAGER','BILLING_MANAGER','SUPPORT','READ_ONLY','SERVICE_CUSTOMER_READ')")
    public String phoneNumber(CustomerResponse customer) { return customer.phoneNumber(); }
}
