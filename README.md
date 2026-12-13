# Policy Pulse — Customer Service

Policy Pulse Customer Service is a Java and Spring Boot GraphQL microservice responsible for customer management, customer-to-policy associations, notification preferences, and customer information retrieval.

The service provides a GraphQL-based interface for the React frontend and internal backend services while maintaining independent PostgreSQL data ownership.

It demonstrates enterprise backend engineering through GraphQL API design, batch data fetching, cross-service validation, secure service-to-service communication, relational data management, and automated integration testing.

## Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java 21 |
| Backend Framework | Spring Boot |
| API Technology | Spring GraphQL |
| Query Language | GraphQL |
| Database | PostgreSQL |
| ORM | Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| HTTP Client | WebClient |
| Authentication | Keycloak, OAuth2, JWT |
| Authorization | Spring Security, RBAC |
| Service Authentication | OAuth2 Client Credentials |
| Performance Optimization | GraphQL Batch Resolvers |
| Testing | JUnit, Mockito, Testcontainers |
| Monitoring | Spring Boot Actuator |
| Containerization | Docker |
| Build Tool | Maven |
| Version Control | Git, GitHub |

## Overall Microservices Architecture

```mermaid
flowchart TD
    U[User] --> UI[React TypeScript UI]
    UI --> G[Vite Proxy / Nginx]

    G -->|REST| P[Policy Service]
    G -->|GraphQL| C[Customer Service]
    G -->|REST| B[Billing Service]
    G -->|REST| N[Notification Service]

    P --> PDB[(Policy Database)]
    C --> CDB[(Customer Database)]
    B --> BDB[(Billing Database)]
    N --> NDB[(Notification Database)]

    P --> S3[Amazon S3]
    B -->|Payment Requests| S[Stripe]
    S -->|Webhooks| B
    B --> R[(Redis)]

    P -->|Policy and Document Events| K[Apache Kafka]
    B -->|Payment Events| K
    K -->|Consume Events| N

    C -->|REST Policy Validation| P
    N -->|GraphQL Recipient Lookup| C

    GC[Internal gRPC Client] -->|gRPC| N
```

Each microservice maintains independent database ownership and business responsibilities.

Customer Service owns customer profiles, policy associations, and notification preferences.

Notification Service retrieves customer recipient information through GraphQL rather than directly accessing Customer Service database tables.

## Customer Service Internal Architecture

```mermaid
flowchart TD
    UI[React UI] -->|GraphQL| Security[Spring Security]
    N[Notification Service] -->|Authenticated GraphQL| Security

    Security --> Resolver[GraphQL Controllers and Resolvers]

    Resolver --> CS[Customer Business Logic]
    Resolver --> BR[Batch Resolvers]

    CS --> CR[Customer Repository]
    CS --> CPR[Customer Policy Repository]
    CS --> PR[Preference Repository]

    BR --> CPR
    BR --> PR

    CR --> DB[(PostgreSQL)]
    CPR --> DB
    PR --> DB

    CS --> Client[Policy Service HTTP Client]
    Client -->|Authenticated REST Request| P[Policy Service]
```

The application separates GraphQL request handling, business logic, persistence, batch data fetching, and external service communication.

## Core Features

### Customer Management

- Create and retrieve customer profiles.
- Update existing customer information.
- Delete customers through authorized operations.
- Manage customer contact information.
- Maintain customer status.
- Support paginated customer retrieval.
- Provide controlled sorting options.

### Customer-to-Policy Associations

- Associate customers with insurance policies.
- Support multiple customers associated with a policy.
- Retrieve customers by policy ID.
- Validate policy existence before creating associations.
- Maintain independent database ownership.
- Store policy IDs as external references rather than cross-database foreign keys.

### Notification Preferences

- Manage email notification preferences.
- Manage SMS notification preferences.
- Maintain preferred communication language.
- Support nullable preferences for customers who have not configured them.
- Expose recipient information to Notification Service through GraphQL.

### GraphQL API

- Strongly typed GraphQL schema.
- Query and mutation operations.
- Flexible field selection.
- Batch data fetching.
- Controlled pagination and sorting.
- Structured GraphQL error responses.
- Query-level, mutation-level, and sensitive-field authorization.

## Database Ownership

Customer Service exclusively owns its PostgreSQL database.

```mermaid
flowchart LR
    C[Customer Service] --> CDB[(Customer Database)]
    P[Policy Service] --> PDB[(Policy Database)]
    N[Notification Service] --> NDB[(Notification Database)]

    C -->|REST Validation| P
    N -->|GraphQL Lookup| C
```

### Database Design Principles

- Each microservice owns its persistent data.
- No service directly accesses another service's repositories.
- No cross-database foreign keys.
- Policy identifiers are external references.
- Cross-service validation occurs through supported APIs.
- Flyway manages database schema evolution.

This architecture preserves service boundaries and reduces database-level coupling between independently maintained microservices.

## Customer Domain Model

### Customer

Represents customer profile and contact information.

| Field | Description |
|---|---|
| `id` | Internal customer identifier |
| `email` | Customer email address |
| `phoneNumber` | Customer contact number |
| `status` | Current customer status |
| `preferences` | Customer notification preferences |
| Policy associations | References to associated insurance policies |

### Customer Preferences

| Field | Description |
|---|---|
| `emailNotifications` | Email notification preference |
| `smsNotifications` | SMS notification preference |
| `preferredLanguage` | Preferred communication language |

### Customer Policy Association

The customer-to-policy relationship connects an internal customer record with an externally owned insurance policy identifier.

Policy records remain under Policy Service ownership.

## GraphQL API

Default application URL:

```text
http://localhost:8082
```

GraphQL endpoint:

```http
POST /graphql
Content-Type: application/json
Authorization: Bearer <access-token>
```

GraphQL allows clients to request only the fields required for their specific workflow.

The security configuration permits authenticated POST requests to `/graphql`.

The optional GraphiQL interface is not exposed by the existing security chain. Use an authenticated GraphQL client or the React frontend.

## GraphQL Recipient Lookup

Notification Service retrieves customer information using the following GraphQL query.

```graphql
query Recipients($policyId: ID!) {
  customersByPolicyId(policyId: $policyId) {
    id
    email
    phoneNumber
    status
    preferences {
      emailNotifications
      smsNotifications
      preferredLanguage
    }
  }
}
```

### Query Variables

```json
{
  "policyId": "1"
}
```

### Example Response

```json
{
  "data": {
    "customersByPolicyId": [
      {
        "id": "101",
        "email": "customer@example.com",
        "phoneNumber": null,
        "status": "ACTIVE",
        "preferences": {
          "emailNotifications": true,
          "smsNotifications": false,
          "preferredLanguage": "ENGLISH"
        }
      }
    ]
  }
}
```

The response above illustrates the documented recipient contract.

### Recipient Lookup Behavior

- Returns all customers associated with the requested policy.
- Returns an empty list when no customers are associated.
- Returns null preferences when a customer has not configured preferences.
- Fetches customer contacts together with policy relationships.
- Uses batch resolvers for preferences and policy collections.

Notification Service independently selects eligible recipients using explicit notification preferences and nonblank contact information.

Customer status does not automatically disable notifications.

## GraphQL Performance Optimization

GraphQL can introduce an N+1 query problem when nested fields are resolved independently for every returned parent record.

For example, retrieving 100 customers and independently fetching preferences for every customer could result in one customer query followed by 100 additional preference queries.

Customer Service uses batch resolvers for customer preferences and policy collections to reduce unnecessary database access.

```mermaid
flowchart TD
    Q[GraphQL Customer Query] --> C[Fetch Customer Records]
    C --> B[Collect Customer Identifiers]
    B --> P[Batch Fetch Preferences]
    B --> L[Batch Fetch Policy Relationships]
    P --> R[Assemble GraphQL Response]
    L --> R
```

### Benefits of Batch Resolution

- Reduces redundant database queries.
- Improves nested GraphQL data retrieval.
- Supports efficient customer list processing.
- Separates relationship resolution from individual field access.
- Helps prevent N+1 query behavior.

Customer contact information is fetched together with the associated relationships when resolving notification recipients.

## Pagination and Sorting

Customer lists support controlled pagination and sorting.

| Parameter | Supported Values |
|---|---|
| Page | Integer greater than or equal to 0 |
| Size | 1–100 |
| Sort direction | `asc` or `desc` |
| Sort field | Allowlisted fields only |

Validation also applies when clients explicitly provide null arguments.

These restrictions help prevent invalid pagination, uncontrolled result sizes, and unsupported sorting requests.

## Cross-Service Policy Validation

Customer Service validates policy existence before creating a customer-to-policy association.

The `linkPolicyToCustomer` GraphQL mutation synchronously invokes Policy Service:

```http
GET /api/policies/{id}
```

```mermaid
sequenceDiagram
    participant UI as React UI
    participant C as Customer Service
    participant KC as Keycloak
    participant P as Policy Service
    participant DB as Customer Database

    UI->>C: linkPolicyToCustomer mutation
    C->>KC: Obtain machine access token
    KC-->>C: Access token
    C->>P: GET /api/policies/{id}

    alt Policy exists
        P-->>C: Valid policy response
        C->>DB: Save customer-policy association
        C-->>UI: Return mutation result
    else Policy missing
        P-->>C: Not Found
        C-->>UI: GraphQL NOT_FOUND error
    else Upstream failure or timeout
        P-->>C: Error or unavailable response
        C-->>UI: GraphQL UPSTREAM_UNAVAILABLE error
    end
```

### Policy Validation Rules

| Policy Service Outcome | Customer Service Behavior |
|---|---|
| Valid policy response | Save customer-policy relationship |
| Policy does not exist | Return `NOT_FOUND` |
| HTTP failure | Return `UPSTREAM_UNAVAILABLE` |
| Invalid response | Return `UPSTREAM_UNAVAILABLE` |
| Request timeout | Return `UPSTREAM_UNAVAILABLE` |

Failed validation leaves the customer-policy association unsaved.

### Validation Before Persistence

The service requires successful Policy Service validation before storing the relationship.

This avoids knowingly creating an association with a nonexistent policy.

However, synchronous validation does not prevent a policy from being deleted concurrently or later.

The validation is not a distributed transaction and does not provide cross-service referential integrity guarantees.

## Synchronous vs. Asynchronous Communication

Policy Pulse uses different communication mechanisms according to business requirements.

| Communication | Mechanism | Purpose |
|---|---|---|
| React → Customer Service | GraphQL | Customer management |
| Customer → Policy Service | REST | Immediate policy validation |
| Notification → Customer Service | GraphQL | Recipient and preference lookup |
| Billing → Notification Service | Kafka | Asynchronous payment events |
| Policy → Notification Service | Kafka | Policy and document events |
| Internal client → Notification Service | gRPC | Notification acceptance and status |

Policy validation uses synchronous communication because the mutation requires an immediate validation result.

Kafka continues to handle asynchronous business events in other services.

gRPC is implemented within Notification Service and does not replace GraphQL or Kafka.

## Customer Integration Configuration

| Environment Variable | Default / Purpose |
|---|---|
| `POLICY_SERVICE_URL` | `http://localhost:8080` |
| `POLICY_SERVICE_TIMEOUT` | `PT3S` |

The default Policy Service timeout is three seconds.

Timeouts and invalid upstream responses are handled as integration failures rather than allowing an unvalidated relationship to be persisted.

## Notification Recipient Integration

```mermaid
sequenceDiagram
    participant K as Kafka
    participant N as Notification Service
    participant KC as Keycloak
    participant C as Customer Service
    participant DB as Customer Database

    K->>N: Deliver payment or policy event
    N->>KC: Obtain machine access token
    KC-->>N: Access token
    N->>C: customersByPolicyId GraphQL query
    C->>DB: Retrieve linked customers
    C->>DB: Batch retrieve preferences
    C-->>N: Customer contacts and preferences
    N->>N: Evaluate channel consent
    N->>N: Queue eligible notifications
```

Customer Service supplies customer information and preferences.

Notification Service remains responsible for recipient eligibility, notification generation, delivery scheduling, and retry behavior.

## GraphQL Error Handling

GraphQL operations expose structured errors using error extension codes.

| Error Code | Description |
|---|---|
| `NOT_FOUND` | Referenced policy does not exist |
| `UPSTREAM_UNAVAILABLE` | Policy Service request fails, times out, or returns an invalid response |
| `FORBIDDEN` | Caller lacks the required operation or field permission |

Example:

```json
{
  "errors": [
    {
      "message": "Policy Service unavailable",
      "extensions": {
        "code": "UPSTREAM_UNAVAILABLE"
      }
    }
  ]
}
```

The message above is illustrative. Clients should use the documented extension code rather than relying on an exact human-readable error message.

GraphQL errors may be present in a successful HTTP response, so clients must inspect the GraphQL response body in addition to the HTTP status.

## Security Architecture

Customer Service operates as an OAuth2 Resource Server and uses JWT-based authentication with backend method authorization.

```mermaid
flowchart TD
    U[Staff User] --> UI[React Application]
    UI <-->|Authentication / PKCE| KC[Keycloak]

    UI -->|Bearer JWT| G[Customer GraphQL API]
    G --> SS[Spring Security]
    SS --> MA[Method and Field Authorization]
    MA --> CS[Customer Service]

    N[Notification Service] -->|OAuth2 Client Credentials| KC
    KC -->|Machine Token| N
    N -->|Authenticated Recipient Query| G

    CS -->|OAuth2 Client Credentials| KC
    KC -->|Machine Token| CS
    CS -->|Authenticated Policy Validation| P[Policy Service]
```

### Security Features

- OAuth2 resource-server authentication.
- JWT signature and issuer validation.
- Role-based access control.
- GraphQL query and mutation authorization.
- Sensitive-field authorization.
- OAuth2 machine credentials.
- Authenticated service-to-service communication.
- Configurable CORS allowlist.
- Backend-enforced authorization.

Frontend visibility is not treated as a substitute for backend authorization.

## Role-Based Authorization

| Operation | Authorized Roles |
|---|---|
| Read customer information | Configured staff roles |
| Create customer | ADMIN, POLICY_MANAGER |
| Update customer | ADMIN, POLICY_MANAGER |
| Link policy to customer | ADMIN, POLICY_MANAGER |
| Delete customer | ADMIN |
| Update notification preferences | ADMIN, POLICY_MANAGER, SUPPORT |

Unauthorized GraphQL operations use:

```text
extensions.code = FORBIDDEN
```

The authorization model is staff-wide and does not claim per-customer ownership or tenant-level isolation.

## Service-to-Service Authentication

Internal service communication uses OAuth2 client credentials.

| Client Identity | Purpose |
|---|---|
| `policy-pulse-customer` | Authenticate Policy Service validation requests |
| `policy-pulse-notification` | Authenticate GraphQL recipient lookup |

The machine identities have separate responsibilities and permissions.

Private OAuth2 client secrets must remain outside source control.

## Application Configuration

### Database and Service Configuration

| Environment Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `POLICY_SERVICE_URL` | Policy Service base URL |
| `POLICY_SERVICE_TIMEOUT` | Policy validation timeout |

### Security Configuration

| Environment Variable | Purpose |
|---|---|
| `OIDC_ISSUER` | OpenID Connect issuer |
| `OIDC_JWK_SET_URI` | JWT verification key-set URL |
| `OIDC_TOKEN_URI` | OAuth2 token endpoint |
| `CUSTOMER_CLIENT_SECRET` | Private machine-client secret |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins |

Use exact allowed origins and environment-specific configuration.

Never commit real database passwords, OAuth2 client secrets, or production credentials.

## Getting Started

### Prerequisites

- Java 21
- Maven or Maven Wrapper
- PostgreSQL
- Docker for integration testing
- Running Policy Service for policy-link validation
- Configured OAuth2 and Keycloak infrastructure

### Clone the Repository

```bash
git clone https://github.com/siva-sai-udaygiri/policy-pulse-customer-service.git

cd policy-pulse-customer-service
```

### Database Configuration

Configure `DB_PASSWORD` and, if necessary, override `DB_URL` and `DB_USERNAME`.

Flyway applies the configured database migrations automatically during application startup.

### Run on Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### Run on Linux or macOS

```bash
./mvnw spring-boot:run
```

Default application port:

```text
8082
```

GraphQL API:

```text
http://localhost:8082/graphql
```

## Testing and Verification

The application includes automated tests for GraphQL contracts, database persistence, service integration, and validation-before-write behavior.

### Run Tests on Windows

```powershell
.\mvnw.cmd test
```

### Run Tests on Linux or macOS

```bash
./mvnw test
```

Docker must be available for PostgreSQL Testcontainers integration tests.

### Documented Test Coverage

| Test Scenario | Purpose |
|---|---|
| Recipient cardinality | Verify all associated customers are returned |
| Recipient fetching | Verify customer relationship and contact retrieval |
| GraphQL recipient contracts | Verify the customer lookup response |
| Nullable preferences | Verify customers without configured preferences |
| Policy HTTP failures | Verify upstream integration error handling |
| Policy timeouts | Verify bounded cross-service communication |
| Validation before write | Verify invalid associations are not persisted |

## Health Checks

Health endpoints are available under:

```text
/actuator/health
```

These endpoints support application and infrastructure health verification.

## Engineering Highlights

| Engineering Concept | Application |
|---|---|
| GraphQL | Flexible, strongly typed customer APIs |
| Batch Resolvers | Efficient nested data retrieval |
| N+1 Query Avoidance | Reduced redundant database queries |
| Microservice Database Ownership | Independent customer data persistence |
| External References | Policy associations without cross-database foreign keys |
| Synchronous REST Integration | Immediate policy validation |
| Validation Before Persistence | Prevent invalid relationship creation |
| WebClient | HTTP-based service integration |
| Timeout Handling | Bounded upstream communication |
| GraphQL Error Contracts | Structured client-facing error codes |
| Pagination Validation | Controlled result sizes |
| OAuth2 | Secure application communication |
| JWT | Authenticated API requests |
| Client Credentials | Machine-to-machine authentication |
| Method Authorization | Backend-enforced operation permissions |
| Field Authorization | Protection of sensitive GraphQL fields |
| Flyway | Controlled schema evolution |
| Testcontainers | PostgreSQL-backed integration verification |

## Related Microservices

| Component | Responsibility | Repository |
|---|---|---|
| Policy Service | Insurance policy management and S3 document storage | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-api) |
| Customer Service | GraphQL, customer management and preferences | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-customer-service) |
| Billing Service | Stripe payments, reconciliation and transactional outbox | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-billing-service) |
| Notification Service | Kafka, gRPC and notification delivery | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service) |
| React UI | Centralized insurance management frontend | [GitHub](https://github.com/siva-sai-udaygiri/policy-pulse-ui) |

## Additional Documentation

- [Application Security Guide](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service/blob/master/docs/SECURITY.md)
- [Security Verification Report](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service/blob/master/docs/SECURITY-VERIFICATION-2026-10-29.md)
- [Local Microservices Deployment](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service/blob/master/deploy/local/README.md)
- [Platform Completion and Verification Report](https://github.com/siva-sai-udaygiri/policy-pulse-notification-service/blob/master/docs/FINAL-REPORT.md)

## Production Readiness Considerations

Additional production verification should cover:

- GraphQL query complexity and resource limits.
- Performance under concurrent workloads.
- Cross-service timeout and availability behavior.
- Customer-policy relationship consistency following policy deletion.
- Fine-grained ownership and tenant isolation where required.
- Secure credential management.
- TLS and private network configuration.
- Distributed tracing and monitoring.
- Dependency and container vulnerability remediation.
- Database backup and disaster recovery.

## Project Objective

Policy Pulse Customer Service demonstrates enterprise backend engineering through GraphQL API design, efficient relational data fetching, independent microservice persistence, synchronous service integration, validation-before-write behavior, OAuth2 security, and automated integration testing.

The project is maintained for hands-on software engineering practice and portfolio development.
