package com.policypulse.customer.mapper;

import com.policypulse.customer.domain.Customer;
import com.policypulse.customer.domain.CustomerPreference;
import com.policypulse.customer.dto.CustomerPreferenceInput;
import com.policypulse.customer.dto.CustomerPreferenceResponse;
import org.springframework.stereotype.Component;

@Component
public class CustomerPreferenceMapper {

    public CustomerPreference toEntity(
            Customer customer,
            CustomerPreferenceInput input) {

        CustomerPreference preference = new CustomerPreference();

        preference.setCustomer(customer);
        preference.setEmailNotifications(input.emailNotifications());
        preference.setSmsNotifications(input.smsNotifications());
        preference.setPreferredLanguage(input.preferredLanguage());

        return preference;
    }

    public CustomerPreferenceResponse toResponse(
            CustomerPreference preference) {

        return new CustomerPreferenceResponse(
                preference.getId(),
                preference.isEmailNotifications(),
                preference.isSmsNotifications(),
                preference.getPreferredLanguage(),
                preference.getCreatedAt(),
                preference.getUpdatedAt()
        );
    }
}