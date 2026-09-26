package com.policypulse.customer.service;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.domain.CustomerPreference;
import com.policypulse.customer.domain.PreferredLanguage;
import com.policypulse.customer.dto.CustomerPreferenceInput;
import com.policypulse.customer.dto.CustomerPreferenceResponse;
import com.policypulse.customer.mapper.CustomerMapper;
import com.policypulse.customer.mapper.CustomerPolicyMapper;
import com.policypulse.customer.mapper.CustomerPreferenceMapper;
import com.policypulse.customer.repository.CustomerPolicyRepository;
import com.policypulse.customer.repository.CustomerPreferenceRepository;
import com.policypulse.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private CustomerPolicyRepository customerPolicyRepository;

    @Mock
    private CustomerPolicyMapper customerPolicyMapper;

    @Mock
    private CustomerPreferenceRepository customerPreferenceRepository;

    @Mock
    private CustomerPreferenceMapper customerPreferenceMapper;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void setCustomerPreferences_shouldCreatePreferenceWhenNotExisting() {

        Long customerId = 1L;

        CustomerPreferenceInput input =
                new CustomerPreferenceInput(
                        true,
                        false,
                        PreferredLanguage.HINDI
                );

        Customer customer = new Customer();

        CustomerPreference preference = new CustomerPreference();
        preference.setCustomer(customer);
        preference.setEmailNotifications(true);
        preference.setSmsNotifications(false);
        preference.setPreferredLanguage(PreferredLanguage.HINDI);

        CustomerPreferenceResponse expectedResponse =
                new CustomerPreferenceResponse(
                        1L,
                        true,
                        false,
                        PreferredLanguage.HINDI,
                        null,
                        null
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(customerPreferenceRepository.findByCustomerId(customerId))
                .thenReturn(Optional.empty());

        when(customerPreferenceMapper.toEntity(customer, input))
                .thenReturn(preference);

        when(customerPreferenceRepository.save(preference))
                .thenReturn(preference);

        when(customerPreferenceMapper.toResponse(preference))
                .thenReturn(expectedResponse);

        CustomerPreferenceResponse result =
                customerService.setCustomerPreferences(customerId, input);

        assertEquals(PreferredLanguage.HINDI, result.preferredLanguage());
        assertEquals(true, result.emailNotifications());
        assertEquals(false, result.smsNotifications());

        verify(customerPreferenceRepository).save(preference);
    }
    @Test
    void setCustomerPreferences_shouldUpdateExistingPreference() {

        Long customerId = 1L;

        CustomerPreferenceInput input =
                new CustomerPreferenceInput(
                        true,
                        false,
                        PreferredLanguage.HINDI
                );

        Customer customer = new Customer();

        // Existing preference already in DB
        CustomerPreference existingPreference = new CustomerPreference();
        existingPreference.setCustomer(customer);
        existingPreference.setEmailNotifications(false);
        existingPreference.setSmsNotifications(true);
        existingPreference.setPreferredLanguage(PreferredLanguage.ENGLISH);

        CustomerPreferenceResponse expectedResponse =
                new CustomerPreferenceResponse(
                        1L,
                        true,
                        false,
                        PreferredLanguage.HINDI,
                        null,
                        null
                );

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        when(customerPreferenceRepository.findByCustomerId(customerId))
                .thenReturn(Optional.of(existingPreference));

        when(customerPreferenceRepository.save(existingPreference))
                .thenReturn(existingPreference);

        when(customerPreferenceMapper.toResponse(existingPreference))
                .thenReturn(expectedResponse);

        CustomerPreferenceResponse result =
                customerService.setCustomerPreferences(customerId, input);

        assertEquals(PreferredLanguage.HINDI, result.preferredLanguage());
        assertEquals(true, result.emailNotifications());
        assertEquals(false, result.smsNotifications());

        verify(customerPreferenceMapper, never())
                .toEntity(any(Customer.class), any(CustomerPreferenceInput.class));

        verify(customerPreferenceRepository)
                .save(existingPreference);
    }
}