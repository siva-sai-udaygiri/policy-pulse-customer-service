package com.policypulse.customer.dto;

import com.policypulse.customer.domain.CustomerStatus;

import java.time.OffsetDateTime;

public record CustomerResponse(
        Long id,
        String customerNumber,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        CustomerStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}