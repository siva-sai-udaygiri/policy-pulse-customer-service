package com.policypulse.customer.service;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.domain.CustomerPolicy;
import com.policypulse.customer.domain.CustomerPreference;
import com.policypulse.customer.dto.*;
import com.policypulse.customer.exception.CustomerAlreadyExistsException;
import com.policypulse.customer.exception.CustomerNotFoundException;
import com.policypulse.customer.mapper.CustomerMapper;
import com.policypulse.customer.mapper.CustomerPolicyMapper;
import com.policypulse.customer.mapper.CustomerPreferenceMapper;
import com.policypulse.customer.repository.CustomerPolicyRepository;
import com.policypulse.customer.repository.CustomerPreferenceRepository;
import com.policypulse.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.policypulse.customer.domain.CustomerStatus;
import com.policypulse.customer.dto.CustomerPageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final CustomerPolicyRepository customerPolicyRepository;
    private final CustomerPolicyMapper customerPolicyMapper;
    private final CustomerPreferenceRepository customerPreferenceRepository;
    private final CustomerPreferenceMapper customerPreferenceMapper;

    public CustomerService(
            CustomerRepository customerRepository,
            CustomerMapper customerMapper,
            CustomerPolicyRepository customerPolicyRepository,
            CustomerPolicyMapper customerPolicyMapper,
            CustomerPreferenceRepository customerPreferenceRepository,
            CustomerPreferenceMapper customerPreferenceMapper) {

        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
        this.customerPolicyRepository = customerPolicyRepository;
        this.customerPolicyMapper = customerPolicyMapper;
        this.customerPreferenceRepository = customerPreferenceRepository;
        this.customerPreferenceMapper = customerPreferenceMapper;
    }

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerInput input) {

        if (customerRepository.existsByCustomerNumber(input.customerNumber())) {
            throw new CustomerAlreadyExistsException("Customer number already exists");
        }

        if (customerRepository.existsByEmail(input.email())) {
            throw new CustomerAlreadyExistsException("Customer number already exists");
        }

        Customer customer = customerMapper.toEntity(input);

        Customer savedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(savedCustomer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(Long id) {

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        return customerMapper.toResponse(customer);
    }
    @Transactional
    public CustomerResponse updateCustomer(Long id, UpdateCustomerInput input) {

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        if (input.firstName() != null) {
            customer.setFirstName(input.firstName());
        }

        if (input.lastName() != null) {
            customer.setLastName(input.lastName());
        }

        if (input.email() != null) {

            if (!input.email().equals(customer.getEmail())
                    && customerRepository.existsByEmail(input.email())) {

                throw new IllegalArgumentException("Email already exists");
            }

            customer.setEmail(input.email());
        }

        if (input.phoneNumber() != null) {
            customer.setPhoneNumber(input.phoneNumber());
        }

        if (input.status() != null) {
            customer.setStatus(input.status());
        }

        Customer updatedCustomer = customerRepository.save(customer);

        return customerMapper.toResponse(updatedCustomer);
    }

    @Transactional
    public boolean deleteCustomer(Long id) {

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));

        customerRepository.delete(customer);

        return true;
    }

    @Transactional
    public CustomerPolicyResponse linkPolicyToCustomer(
            Long customerId,
            LinkPolicyInput input) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(customerId));

        if (customerPolicyRepository.existsByCustomerIdAndPolicyId(
                customerId,
                input.policyId())) {

            throw new CustomerAlreadyExistsException(
                    "Policy already linked to customer"
            );
        }

        CustomerPolicy customerPolicy =
                customerPolicyMapper.toEntity(customer, input);

        CustomerPolicy savedCustomerPolicy =
                customerPolicyRepository.save(customerPolicy);

        return customerPolicyMapper.toResponse(savedCustomerPolicy);
    }

    @Transactional(readOnly = true)
    public List<CustomerPolicyResponse> getPoliciesForCustomer(Long customerId) {

        return customerPolicyRepository.findByCustomerId(customerId)
                .stream()
                .map(customerPolicyMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<CustomerPolicyResponse>> getPoliciesForCustomers(
            List<Long> customerIds) {

        return customerPolicyRepository.findByCustomerIdIn(customerIds)
                .stream()
                .collect(Collectors.groupingBy(
                        customerPolicy -> customerPolicy.getCustomer().getId(),
                        Collectors.mapping(
                                customerPolicyMapper::toResponse,
                                Collectors.toList()
                        )
                ));
    }

    @Transactional(readOnly = true)
    public CustomerPageResponse getCustomers(
            Integer page,
            Integer size,
            CustomerStatus status,
            String sortBy,
            String sortDir) {

        Sort.Direction direction =
                "desc".equalsIgnoreCase(sortDir)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy)
        );

        Page<Customer> customerPage;

        if (status != null) {
            customerPage = customerRepository.findByStatus(status, pageable);
        } else {
            customerPage = customerRepository.findAll(pageable);
        }

        List<CustomerResponse> customers =
                customerPage.getContent()
                        .stream()
                        .map(customerMapper::toResponse)
                        .toList();

        return new CustomerPageResponse(
                customers,
                customerPage.getNumber(),
                customerPage.getSize(),
                customerPage.getTotalElements(),
                customerPage.getTotalPages()
        );
    }

    @Transactional
    public CustomerPreferenceResponse setCustomerPreferences(
            Long customerId,
            CustomerPreferenceInput input) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(customerId));

        CustomerPreference preference =
                customerPreferenceRepository.findByCustomerId(customerId)
                        .orElseGet(() ->
                                customerPreferenceMapper.toEntity(customer, input));

        preference.setEmailNotifications(input.emailNotifications());
        preference.setSmsNotifications(input.smsNotifications());
        preference.setPreferredLanguage(input.preferredLanguage());

        CustomerPreference savedPreference =
                customerPreferenceRepository.save(preference);

        return customerPreferenceMapper.toResponse(savedPreference);
    }
    @Transactional(readOnly = true)
    public Map<Long, CustomerPreferenceResponse> getPreferencesForCustomers(
            List<Long> customerIds) {

        return customerPreferenceRepository.findByCustomerIdIn(customerIds)
                .stream()
                .collect(Collectors.toMap(
                        preference -> preference.getCustomer().getId(),
                        customerPreferenceMapper::toResponse
                ));
    }
}
