package com.policypulse.customer.dto;

import com.policypulse.customer.domain.RelationshipType;

import java.time.OffsetDateTime;

public record CustomerPolicyResponse(
        Long id,
        Long policyId,
        RelationshipType relationshipType,
        OffsetDateTime createdAt
) {
}