package com.policypulse.customer.dto;

import com.policypulse.customer.domain.PreferredLanguage;

import java.time.OffsetDateTime;

public record CustomerPreferenceResponse(
        Long id,
        Boolean emailNotifications,
        Boolean smsNotifications,
        PreferredLanguage preferredLanguage,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}