package com.policypulse.customer.dto;

import com.policypulse.customer.domain.PreferredLanguage;
import jakarta.validation.constraints.NotNull;

public record CustomerPreferenceInput(

        @NotNull
        Boolean emailNotifications,

        @NotNull
        Boolean smsNotifications,

        @NotNull
        PreferredLanguage preferredLanguage

) {
}