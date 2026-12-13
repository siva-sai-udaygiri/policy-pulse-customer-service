package com.policypulse.customer.exception;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.Map;

@ControllerAdvice
public class GraphqlExceptionHandler {
    @GraphQlExceptionHandler
    public GraphQLError forbidden(org.springframework.security.access.AccessDeniedException ex, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).message("You do not have permission to perform this operation")
                .errorType(ErrorType.FORBIDDEN).extensions(Map.of("code", "FORBIDDEN")).build();
    }


    @GraphQlExceptionHandler
    public GraphQLError handlePolicyNotFound(PolicyNotFoundException ex, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).message(ex.getMessage())
                .errorType(ErrorType.NOT_FOUND).build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handlePolicyUnavailable(PolicyServiceUnavailableException ex, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).message(ex.getMessage())
                .errorType(ErrorType.INTERNAL_ERROR).extensions(Map.of("code", "UPSTREAM_UNAVAILABLE")).build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleInvalidArgument(IllegalArgumentException ex, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).message(ex.getMessage())
                .errorType(ErrorType.BAD_REQUEST).build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleIntegrityViolation(DataIntegrityViolationException ex, DataFetchingEnvironment environment) {
        return GraphqlErrorBuilder.newError(environment).message("Customer data conflicts with an existing record")
                .errorType(ErrorType.BAD_REQUEST).build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleCustomerNotFound(
            CustomerNotFoundException ex,
            DataFetchingEnvironment environment) {

        return GraphqlErrorBuilder.newError(environment)
                .message(ex.getMessage())
                .errorType(ErrorType.NOT_FOUND)
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError handleCustomerAlreadyExists(
            CustomerAlreadyExistsException ex,
            DataFetchingEnvironment environment) {

        return GraphqlErrorBuilder.newError(environment)
                .message(ex.getMessage())
                .errorType(ErrorType.BAD_REQUEST)
                .build();
    }
}
