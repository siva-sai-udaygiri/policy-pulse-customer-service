package com.policypulse.customer.dto;

import com.policypulse.customer.domain.RelationshipType;
import jakarta.validation.constraints.NotNull;

public record LinkPolicyInput(

        @NotNull
        Long policyId,

        @NotNull
        RelationshipType relationshipType

) {
}