# incentivepay-incentive-api

[![CI](https://github.com/radithyama/incentivepay-incentive-api/actions/workflows/ci.yml/badge.svg)](https://github.com/radithyama/incentivepay-incentive-api/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Rules engine, approval workflow, disbursement processing, and Spring Batch bulk import for
[IncentivePay](https://github.com/radithyama/incentivepay-platform) - a rules-driven employee/partner
incentive disbursement platform. Part of a 5-repo system; see the
[platform repo](https://github.com/radithyama/incentivepay-platform) for the full architecture, the PRD, and
how to run everything together.

## What this service does

1. Evaluates an `IncentiveEvent` (a sale, a referral, a manual bonus) against an `IncentiveRule`
   (FLAT / PERCENTAGE / TIERED, via the Strategy pattern) to compute a `Disbursement`
2. Routes it to auto-approved or `PENDING_APPROVAL` based on a configurable threshold
3. Once `APPROVED` (auto or by an `approver`), simulates handing off to a payment rail, marks it
   `DISBURSED`, and publishes `disbursement.completed` to Kafka
4. Runs bulk CSV imports as a Spring Batch job with a full per-row audit trail
5. Enforces all of the above behind Keycloak OAuth2 (role-based) + HMAC-SHA256 request signing

## Quickstart (this service standalone)

Requires Docker.

```bash
docker-compose up --build
```

Brings up its own Postgres, Redpanda, and Keycloak (pre-loaded with the `incentivepay` realm from
`keycloak/realm-export.json`), then the service itself on **http://localhost:8080**.

To run this service as part of the **full stack** (with `ledger-service`, `notification-service`, and the
frontend all wired together), use [`incentivepay-platform`](https://github.com/radithyama/incentivepay-platform)
instead - clone all 5 repos as siblings and run its `docker-compose.yml`.

### Running without Docker

You need a reachable Postgres, Kafka (or Redpanda), and Keycloak. Point the service at them via env vars
(see `src/main/resources/application.yml` for the full list and defaults):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/incentive_api
export DB_USER=incentive_api
export DB_PASSWORD=incentive_api
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export KEYCLOAK_JWK_SET_URI=http://localhost:8081/realms/incentivepay/protocol/openid-connect/certs
export HMAC_SECRET=dev-only-shared-secret-change-me

mvn spring-boot:run
```

## Running tests

```bash
mvn test
```

No Docker needed - everything here is pure JUnit5/Mockito unit tests or `@WebMvcTest` slice tests with mocked
repositories/JWTs. Coverage includes:

- `TieredRuleStrategyTest` - the marginal/tax-bracket-style tiered calculation, including the boundary cases
  (an amount landing exactly on a tier threshold) that are the easy way to get this kind of rule wrong
- `DisbursementStateMachineTest` - every legal and illegal status transition
- `CsvRowProcessorTest` / `IncentiveEventItemWriterTest` - batch-import row validation and the
  duplicate/business-failure handling that keeps one bad CSV row from failing the whole chunk
- `DisbursementControllerAuthorizationTest` - the explicit "a `viewer` token hitting `/approve` gets 403, not
  200" test

Testcontainers-based integration tests (real Postgres + Kafka + Keycloak) aren't written yet - see the
platform repo's [`AI_USAGE.md`](https://github.com/radithyama/incentivepay-platform/blob/main/AI_USAGE.md)
and [`BACKLOG.md`](https://github.com/radithyama/incentivepay-platform/blob/main/BACKLOG.md).

## API surface

All endpoints are under `/v1`. Every `POST`/`PUT`/`PATCH`/`DELETE` needs `X-Timestamp` + `X-Signature`
headers (see "HMAC request signing" below) in addition to a bearer token.

| Endpoint | Role | Does |
|---|---|---|
| `POST /v1/participants` | `incentive-admin` | Create a participant |
| `GET /v1/participants` | any | List participants |
| `POST /v1/rules` | `incentive-admin` | Create a FLAT/PERCENTAGE/TIERED rule |
| `GET /v1/rules` | any | List rules |
| `POST /v1/events` | `incentive-admin` | Manually submit a single incentive event |
| `GET /v1/disbursements?status=` | any | List disbursements, optionally filtered |
| `POST /v1/disbursements/{id}/approve` | `approver` | Approve a pending disbursement |
| `POST /v1/disbursements/{id}/reject` | `approver` | Reject, with a required `reason` |
| `POST /v1/imports` (multipart) | `incentive-admin` | Run the bulk CSV import job (see below) |
| `GET /v1/imports` / `GET /v1/imports/{jobExecutionId}` | any | Import run history + per-row outcomes |

## Bulk CSV import

`POST /v1/imports` (multipart, `incentive-admin` only) accepts a CSV with columns:

```
participantId,ruleId,eventType,amount,externalEventId,occurredAt
```

(`occurredAt` is optional - ISO-8601 instant, defaults to import time if omitted.)

The job (`ImportJobConfig`) is chunk-oriented: `FlatFileItemReader` → `CsvRowProcessor` (structural
validation - malformed rows are skipped via Spring Batch's skip policy, not job-fatal) →
`IncentiveEventItemWriter` (business logic - duplicate `externalEventId` and per-row business failures like
"participant not found" are caught and recorded, not thrown, so one bad row never fails the whole chunk).

Every row's outcome (`IMPORTED` / `SKIPPED_DUPLICATE` / `FAILED`, with a reason) lands in
`import_row_audits`, keyed by Spring Batch's own `jobExecutionId`, viewable via `GET /v1/imports/{id}`.
Re-uploading the same file (or the same `externalEventId` in a different file) is a no-op for rows already
imported - checked in the writer, and backstopped by a DB unique constraint.

## Security

**Keycloak OAuth2**, four realm roles (`incentive-admin`, `approver`, `finance-ops`, `viewer`) mapped from
the `realm_access.roles` JWT claim to Spring Security authorities (`KeycloakRealmRoleConverter`). Validated
against `jwk-set-uri`, not `issuer-uri` - see the platform README's "Why `jwk-set-uri`" section for why that
matters in Docker.

**HMAC-SHA256 request signing** on every mutating endpoint (`HmacSignatureFilter`): `X-Timestamp` (epoch
seconds, ±300s) and `X-Signature` (hex `HMAC-SHA256("METHOD\nPATH\nTIMESTAMP\nBODY", secret)`, timing-safe
compared via `MessageDigest.isEqual`). The shared secret is `HMAC_SECRET`. Multipart CSV uploads under
`/v1/imports` are exempt (see `HmacSignatureFilter.UNSIGNED_PATH_PREFIX`) - a whole-body-hash scheme doesn't
fit a large file payload well; a production version would sign a manifest/checksum header instead.

## Repo layout

```
src/main/java/com/incentivepay/api/
  domain/      JPA entities (Participant, IncentiveRule, IncentiveEvent, Disbursement, ...)
  rules/       Strategy pattern: RuleCalculationStrategy + Flat/Percentage/Tiered implementations
  service/     DisbursementStateMachine, IncentiveEventService, DisbursementProcessingService, ...
  security/    Keycloak JWT role mapping, HmacSignatureFilter, SecurityConfig
  batch/       Spring Batch job config, reader/processor/writer, ImportRowAudit
  messaging/   Kafka producer for disbursement.completed
  web/         REST controllers + DTOs
src/main/resources/db/migration/   Flyway migrations (source of truth for schema)
keycloak/realm-export.json         Standalone-compose copy of the realm (see platform repo for the canonical one)
```

## License

MIT - see [LICENSE](LICENSE).
