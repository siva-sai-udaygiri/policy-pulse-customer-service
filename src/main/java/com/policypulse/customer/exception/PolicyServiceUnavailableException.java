package com.policypulse.customer.exception;

public class PolicyServiceUnavailableException extends RuntimeException {
    public PolicyServiceUnavailableException() {
        super("Policy Service is unavailable; retry the operation later");
    }

    public PolicyServiceUnavailableException(Throwable cause) {
        super("Policy Service is unavailable; retry the operation later", cause);
    }
}
