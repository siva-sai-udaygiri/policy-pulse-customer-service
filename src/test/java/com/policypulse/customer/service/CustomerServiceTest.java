package com.policypulse.customer.service;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.client.PolicyServiceClient;
import com.policypulse.customer.domain.CustomerPolicy;
import com.policypulse.customer.domain.RelationshipType;
import com.policypulse.customer.dto.LinkPolicyInput;
import com.policypulse.customer.exception.PolicyNotFoundException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Mock
    private PolicyServiceClient policyServiceClient;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void returnsEveryCustomerLinkedToPolicy() {
        Customer first = new Customer();
        Customer second = new Customer();
        CustomerPolicy firstLink = new CustomerPolicy();
        firstLink.setCustomer(first);
        CustomerPolicy secondLink = new CustomerPolicy();
        secondLink.setCustomer(second);
        when(customerPolicyRepository.findByPolicyId(10L)).thenReturn(List.of(firstLink, secondLink));

        assertEquals(2, customerService.getCustomersByPolicyId(10L).size());
        verify(customerMapper).toResponse(first);
        verify(customerMapper).toResponse(second);
    }

    @Test
    void noCustomersIsAnEmptyResult() {
        when(customerPolicyRepository.findByPolicyId(10L)).thenReturn(List.of());
        assertEquals(List.of(), customerService.getCustomersByPolicyId(10L));
    }

    @Test
    void policyMustExistBeforeSavingCustomerRelationship() {
        Customer customer = new Customer();
        LinkPolicyInput input = new LinkPolicyInput(10L, RelationshipType.PRIMARY_HOLDER);
        CustomerPolicy relationship = new CustomerPolicy();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerPolicyMapper.toEntity(customer, input)).thenReturn(relationship);
        when(customerPolicyRepository.save(relationship)).thenReturn(relationship);

        customerService.linkPolicyToCustomer(1L, input);

        var order = inOrder(policyServiceClient, customerPolicyRepository);
        order.verify(policyServiceClient).requirePolicy(10L);
        order.verify(customerPolicyRepository).save(relationship);
    }

    @Test
    void missingPolicyDoesNotCreateARelationship() {
        Customer customer = new Customer();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        doThrow(new PolicyNotFoundException(99L)).when(policyServiceClient).requirePolicy(99L);
        assertThrows(PolicyNotFoundException.class, () -> customerService.linkPolicyToCustomer(1L,
                new LinkPolicyInput(99L, RelationshipType.PRIMARY_HOLDER)));
        verify(customerPolicyRepository, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({"-1,10,id,asc", "0,0,id,asc", "0,101,id,asc", "0,10,unknown,asc", "0,10,id,sideways"})
    void rejectsInvalidPaginationOrSorting(int page, int size, String sort, String direction) {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.getCustomers(page, size, null, sort, direction));
        verifyNoInteractions(customerRepository);
    }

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
