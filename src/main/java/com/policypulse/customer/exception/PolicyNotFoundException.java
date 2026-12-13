package com.policypulse.customer.exception;

public class PolicyNotFoundException extends RuntimeException {
    public PolicyNotFoundException(Long policyId) {
        super("Policy not found: " + policyId);
    }
}
