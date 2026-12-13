package com.policypulse.customer.dto;

import com.policypulse.customer.domain.RelationshipType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record LinkPolicyInput(

        @NotNull
        @Positive
        Long policyId,

        @NotNull
        RelationshipType relationshipType

) {
}
