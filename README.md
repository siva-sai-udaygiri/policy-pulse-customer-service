# Policy Pulse Customer Service

Java 21 / Spring Boot GraphQL service on port 8082. PostgreSQL data belongs exclusively to this service; policy IDs are external references, never cross-database foreign keys.

Set `DB_PASSWORD`, optionally `DB_URL` and `DB_USERNAME`, then run `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`). Migrations run automatically. `POLICY_SERVICE_URL` defaults to `http://localhost:8080`; `POLICY_SERVICE_TIMEOUT` defaults to `PT3S`. The security chain permits authenticated `POST /graphql`; the optional GraphiQL URL is not exposed by that chain. Use an authenticated GraphQL client or the React UI. `CORS_ALLOWED_ORIGINS` accepts a comma-separated allowlist. Health probes are available under `/actuator/health`.

Notification resolves recipients over `POST /graphql`:

```graphql
query Recipients($policyId: ID!) {
  customersByPolicyId(policyId: $policyId) {
    id email phoneNumber status
    preferences { emailNotifications smsNotifications preferredLanguage }
  }
}
```

The query returns all linked customers, an empty list when there are none, and null preferences when customers have not chosen preferences. Contacts are fetched with the relationships; preferences and policy collections use batch resolvers. Notification selects recipients using explicit channel preferences and nonblank contact details. Customer status does not automatically disable notifications.

`linkPolicyToCustomer` synchronously validates the Policy REST endpoint `GET /api/policies/{id}` before saving. Missing policies produce GraphQL `NOT_FOUND`; HTTP failures, invalid responses, and timeouts return an error with `extensions.code = UPSTREAM_UNAVAILABLE`, leaving the relationship unsaved. This validation requires an immediate result; asynchronous business events continue through Kafka in the other services. A concurrent later policy deletion is not prevented by this check.

Customer lists accept page >= 0, size 1–100, `asc`/`desc`, and an allowlisted sort field. These bounds also apply to explicit null arguments.

Run `./mvnw test` with Docker available for PostgreSQL Testcontainers. The suite includes recipient cardinality/fetching, GraphQL recipient and nullable preference contracts, Policy HTTP failures/timeouts, and validation-before-write tests.

Customer GraphQL is an OAuth2 Resource Server. Configure `OIDC_ISSUER`, `OIDC_JWK_SET_URI`, `OIDC_TOKEN_URI`, exact `CORS_ALLOWED_ORIGINS`, and private `CUSTOMER_CLIENT_SECRET`. Policy-link validation authenticates as `policy-pulse-customer`; Notification recipient lookup authenticates as `policy-pulse-notification`. Each query, mutation and sensitive Customer field has backend method authorization. Staff roles read; ADMIN/POLICY_MANAGER create/update/link; ADMIN deletes; ADMIN/POLICY_MANAGER/SUPPORT update preferences. GraphQL permission failures use `extensions.code=FORBIDDEN`. See the [security guide](../../policy-pulse-notification-service/docs/SECURITY.md) for machine scopes and the explicit staff-wide ownership limitation, and the [verification report](../../policy-pulse-notification-service/docs/SECURITY-VERIFICATION-2026-10-29.md) for results.
