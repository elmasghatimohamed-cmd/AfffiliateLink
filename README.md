# AffiliateLink – Affiliation Management Platform

## Overview

AffiliateLink is a REST API built with Spring Boot for managing an affiliate marketing platform.

The application handles four main areas:

- **Profiles:** Publisher and Advertiser registration, retrieval, and administrative status management.
- **Offers:** Offer creation, updating, retrieval, and filtered discovery.
- **Campaigns:** Campaign creation, retrieval, and lifecycle management.
- **Affiliation:** Participations, tracked clicks, conversion postbacks, commissions, campaign budgets, and dashboards.

The application follows a modular architecture using Spring Modulith to separate Profile, Offer and Affiliate responsibilities while allowing them to communicate through explicit module APIs and application events.

## Technology Stack

- Java 17
- Spring Boot 4.1.1
- Spring Web
- Spring Data JPA
- PostgreSQL 16
- Flyway
- Spring Modulith
- Maven
- Docker Compose
- Testcontainers
- JUnit 5 and Mockito
- JaCoCo
- SonarQube

## Architecture

The application is organized into modules:

- **Profile module:** Manages publishers, advertisers, and administrative profile operations.
- **Offer module:** Manages offers, campaigns, and publisher notifications.
- **Affiliate module:** Manages participations, clicks, conversions, commissions, campaign budgets, and dashboards. It reads campaign data through `OfferApi`, publishes budget updates that the Offer module listens to, and deactivates participations when a campaign is paused.
- **Common package:** Contains shared API and exception-handling components.

Each module exposes a public API for communication with other modules. Service contracts are separated from their implementations, allowing controllers and other consumers to depend on interfaces rather than concrete classes.

The Profile module also publishes a `ProfileSuspended` event. The Offer module listens for this event and handles the corresponding campaign suspension workflow.

## Security

Stateless JWT authentication built on Spring Security's **OAuth2 Resource Server** support
(Nimbus `JwtEncoder` / `JwtDecoder`, HS256). No custom JWT filter: the framework's
`BearerTokenAuthenticationFilter` reads and validates the token.

- **Access token**: signed JWT, valid **15 minutes**. Claims: `sub` (profile id), `role`, `ver`, `type=access`, `iat`, `exp`. No e-mail, no password.
  On every request the token is also checked against the account: it must be `ACTIVE` and `ver` must equal the profile's current `token_version`.
  Suspending an account increments `token_version` and revokes its refresh tokens, so every token issued before the suspension is refused at once, even after reactivation.
- **Refresh token**: opaque random value (256 bits), valid **7 days**, stored only as a SHA-256 hash, **rotated on every use** (the previous one is revoked).
- **Roles**: `ADMIN`, `ADVERTISER`, `PUBLISHER`. Everything not explicitly allowed is denied.
- **Passwords**: BCrypt hashes, 8 to 16 characters, never returned or logged. E-mails are normalized (trimmed, lower-case) at registration.

### Security configuration

Copy `.env.example` to `.env` (ignored by Git) and fill in:

| Variable | Description |
|---|---|
| `JWT_SECRET` | HS256 signing key, Base64, at least 256 bits (`openssl rand -base64 32`). The app refuses to start if it is missing or too short. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Initial administrator, created at startup if absent (password 8–16 characters). |
| `POSTGRES_*`, `MAIL_*`, `APP_MAIL_FROM` | Database and mail settings. |

### Authentication endpoints

| Endpoint | Body | Responses |
|---|---|---|
| `POST /api/advertisers`, `POST /api/publishers` | profile + `password` | `201` account created as `PENDING` (an admin must activate it) · `409` e-mail already used |
| `POST /api/auth/login` | `{ "email", "password" }` | `200` `{ accessToken, refreshToken, tokenType: "Bearer", expiresIn: 900 }` · `401` Invalid email or password · `403` Account is not active · `400` |
| `POST /api/auth/refresh` | `{ "refreshToken" }` | `200` new token pair · `401` Invalid refresh token (unknown, expired, revoked or already used) · `403` Account is not active |
| `POST /api/auth/logout` | `{ "refreshToken" }` | `204` always (revokes the whole session) · `400` |

Protected routes expect `Authorization: Bearer <accessToken>`.

### Role matrix

| Route | Allowed roles |
|---|---|
| `POST /api/offers`, `PUT /api/offers/{id}` | ADVERTISER, on its own offers only |
| `POST /api/offres/{id}/campaigns`, `PATCH /api/campaigns/{id}/status` | ADVERTISER, on its own offers only |
| `GET /api/offers`, `/api/offers/{id}`, `/api/campaigns`, `/api/advertisers`, `/api/advertisers/{id}` | Any authenticated user (campaign visibility depends on the role, see below) |
| `GET /api/publishers` | ADVERTISER, ADMIN |
| `GET /api/publishers/{id}` | ADVERTISER, ADMIN; PUBLISHER for its own profile only |
| `PATCH /api/admin/profiles/{id}/status` | ADMIN |

Any other route or method is denied (`403` when authenticated, `401` otherwise).

**Data ownership**: the owner of an offer or campaign is always the authenticated user (token `sub`).
An `advertiserId` sent in the request body is ignored; modifying another advertiser's offer or campaign returns `403`.

**Campaign visibility** (`GET /api/campaigns` and campaigns included in offers), applied in the services and repository:
an advertiser sees the campaigns of its own offers (all statuses), a publisher sees `ACTIVE` campaigns only, an admin sees all.

**Refresh rotation** is atomic: the old refresh token is consumed by a single conditional `UPDATE`, so when several
requests present the same token at the same time, exactly one gets `200` and the others `401`.

### 401 vs 403

- **401 Unauthorized**: the caller is not authenticated: missing, malformed, tampered or expired token
  (`AuthenticationEntryPoint`, with `WWW-Authenticate: Bearer`), or wrong credentials at login.
- **403 Forbidden**: the caller is authenticated but not allowed: wrong role (`AccessDeniedHandler`),
  not the owner of the resource, or account not active.

Both use the same JSON format as every other API error: `timestamp`, `status`, `error`, `message`, `path`.

### Request path

`DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain` → … → **`BearerTokenAuthenticationFilter`**
(reads the Bearer header, validates signature, algorithm, expiry and `type`) → … → **`AuthorizationFilter`** (role matrix)
→ `DispatcherServlet` → controller → service (ownership check).
A refused token stops at `BearerTokenAuthenticationFilter` (401); a refused role stops at `AuthorizationFilter` (403).
Full diagrams of the authorized, 401 and 403 paths: [`docs/filter-chain.md`](docs/filter-chain.md).

### Logs and personal data (law 09-08)

Logs contain technical identifiers only (profile id, token family id). E-mails, names, passwords,
hashes and tokens are never logged; request DTOs mask sensitive fields in `toString()`.

### Security tests

`./mvnw test` runs, among others: `AuthServiceTest` (login, refresh, logout), `AccessTokenServiceTest`,
`AccessTokenValidationTest` (expired, tampered, other key, `alg: none`, refresh-type token),
`RefreshTokenServiceTest`, `SecurityErrorHandlingTest` (401/403 format), ownership tests in
`OfferServiceTest` and `CampaignServiceTest`, e-mail normalization in `AdvertiserServiceTest` and
`PublisherServiceTest`, `AccountStateValidatorTest`, `PublisherSelfAccessRuleTest`, and `ModularityTest`.

### References

- Spring Security architecture: https://docs.spring.io/spring-security/reference/servlet/architecture.html
- OAuth2 Resource Server (JWT): https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
- Authorize HTTP requests: https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html
- Password storage: https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
- Spring Modulith: https://docs.spring.io/spring-modulith/reference/
- OWASP JWT Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html
- OWASP Password Storage Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- RFC 7519 (JWT), RFC 6750 (Bearer token usage), RFC 7009 (token revocation), RFC 6749 §5.1 (`Cache-Control: no-store`)

## Prerequisites

Before running the application, make sure you have:

- JDK 17
- Docker Desktop with Docker Compose
- Git
- PowerShell or another terminal

Docker must be running when executing integration tests that use Testcontainers.

## Configuration

### Environment variables

Create a `.env` file in the project root:

```env
POSTGRES_DB=DB-NAME
POSTGRES_USER=USER-NAME
POSTGRES_PASSWORD=DB-PASSWORD
POSTGRES_PORT=5432
```

### Database configuration

The application connects to PostgreSQL using:

```text
jdbc:postgresql://localhost:${POSTGRES_PORT}/${POSTGRES_DB}
```

Docker Compose runs PostgreSQL 16 and exposes the database through the configured host port. Database data is persisted using the `postgres_data` volume.

### Start PostgreSQL

```powershell
docker compose up -d
```

Check the container status:

```powershell
docker compose ps
```

Validate the Compose configuration:

```powershell
docker compose config --quiet
```

## Running the Application

Start the application with Maven:

```powershell
mvn spring-boot:run
```

The default application port is `8080`.

To use another port:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=YOUR-DESIRED-PORT"
```

### Build the application

```powershell
mvn clean package
```

Run the generated JAR:

```powershell
java -jar target/AffiliateLink-0.0.1-SNAPSHOT.jar
```

## REST API

Base URL:

```text
http://localhost:8080
```

All routes except registration (`POST /api/advertisers`, `POST /api/publishers`) and `/api/auth/*` require
`Authorization: Bearer <accessToken>`. See [Security](#security) for the role matrix.

### 1. Profile Management

The Profile module manages Publisher and Advertiser profiles.

#### Publisher endpoints

| Method | Endpoint | Description | Success |
|---|---|---|---|
| GET | `/api/publishers` | Retrieve all publishers | 200 |
| GET | `/api/publishers/{id}` | Retrieve a publisher by ID | 200 |
| POST | `/api/publishers` | Register a publisher | 201 |

**Create a publisher**

```http
POST /api/publishers
Content-Type: application/json
```

Request body:

```json
{
  "email": "publisher@example.com",
  "firstname": "Mohamed",
  "lastname": "El Masghati",
  "niche": "TECH",
  "bio": "Java developer",
  "country": "Morocco"
}
```

The `niche` field must contain a valid value from the `Niche` enum.

#### Advertiser endpoints

| Method | Endpoint | Description | Success |
|---|---|---|---|
| GET | `/api/advertisers` | Retrieve all advertisers | 200 |
| GET | `/api/advertisers/{id}` | Retrieve an advertiser by ID | 200 |
| POST | `/api/advertisers` | Register an advertiser | 201 |

**Create an advertiser**

```http
POST /api/advertisers
Content-Type: application/json
```

Request body:

```json
{
  "email": "advertiser@example.com",
  "companyName": "Example Company",
  "sector": "Technology",
  "website": "https://example.com"
}
```

#### Administrative profile management

| Method | Endpoint | Description | Success |
|---|---|---|---|
| PATCH | `/api/admin/profiles/{id}/status` | Change a profile's status | 204 |

**Change profile status**

```http
PATCH /api/admin/profiles/1/status
Content-Type: application/json
```

Request body:

```json
{
  "status": "SUSPENDED"
}
```

The status must be a valid value from the `ProfileStatus` enum. Profile status transitions are handled by the administrative service.

### 2. Offer Management

The Offer module allows advertisers to create and maintain offers, while users can discover offers through filtering and pagination.

#### Offer endpoints

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/offers` | Create an offer | 201 |
| GET | `/api/offers` | Search and retrieve offers | 200 |
| GET | `/api/offers/{id}` | Retrieve an offer by ID | 200 |
| PUT | `/api/offers/{id}` | Update an offer | 200 |

**Create an offer**

```http
POST /api/offers
Content-Type: application/json
```

Request body:

```json
{
  "title": "Beauty Essentials",
  "description": "Essential products for everyday care.",
  "landingUrl": "https://example.com/beauty",
  "niche": "BEAUTY",
  "tags": [
    "Makeup",
    "Wellness"
  ]
}
```

The request requires a title, description, valid landing URL, niche, and tags. The owner of the offer is the authenticated advertiser (token `sub`): an `advertiserId` sent in the body is ignored.

**Update an offer**

```http
PUT /api/offers/9
Content-Type: application/json
```

Request body:

```json
{
  "title": "Updated Beauty Essentials",
  "description": "Updated offer description.",
  "landingUrl": "https://example.com/updated-beauty",
  "niche": "BEAUTY",
  "tags": [
    "Makeup",
    "Skincare"
  ]
}
```

**Search offers**

```http
GET /api/offers
```

Supported query parameters:

| Parameter | Type | Description |
|---|---|---|
| `niche` | String | Filter offers by niche |
| `advertiserId` | Long | Filter by advertiser |
| `tag` | String | Filter by tag |
| `keyword` | String | Search using a keyword |
| `page` | Integer | Page number |
| `size` | Integer | Number of results per page |
| `sort` | String | Sorting criteria |

Default pagination:

- Page size: `20`
- Sort field: `createdAt`
- Sort direction: `DESC`

Example:

```http
GET /api/offers?niche=BEAUTY&advertiserId=19&tag=Makeup&keyword=beauty&page=0&size=10&sort=createdAt,desc
```

**Retrieve an offer**

```http
GET /api/offers/9
```

An offer response contains its ID, advertiser ID, title, description, landing URL, niche, creation date, tags, and associated campaigns.

### 3. Campaign Management

Campaigns are associated with offers and contain scheduling, budget, and payout information.

#### Campaign endpoints

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/offres/{id}/campaigns` | Create a campaign for an offer | 201 |
| GET | `/api/campaigns` | Retrieve campaigns, optionally filtered by status | 200 |
| PATCH | `/api/campaigns/{id}/status` | Update a campaign's status | 204 |

**Create a campaign**

```http
POST /api/offres/9/campaigns
Content-Type: application/json
```

Request body:

```json
{
  "name": "Summer Promotion",
  "startDate": "2026-12-01",
  "endDate": "2026-12-31",
  "budget": 10000.00,
  "payoutModel": "<VALID_PAYOUT_MODEL>",
  "payoutValue": 25.00
}
```

The request requires:

- A campaign name.
- A start date and an end date.
- A positive budget.
- A valid payout model.
- A non-negative payout value.

The end date must be after the start date.

Replace `<VALID_PAYOUT_MODEL>` with a value supported by the application's `PayoutModel` enum.

**Retrieve campaigns**

```http
GET /api/campaigns
```

Campaigns can optionally be filtered by status:

```http
GET /api/campaigns?status=ACTIVE
```

The status parameter is case-insensitive and must match a value from the `CampaignStatus` enum.

**Update campaign status**

```http
PATCH /api/campaigns/2/status
Content-Type: application/json
```

Request body:

```json
{
  "status": "PAUSED"
}
```

The campaign status must be a valid `CampaignStatus` value. Invalid lifecycle transitions are rejected by the campaign service.

### 4. Affiliate

#### Endpoints

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/campaigns/{id}/participations` | Join an active campaign and get a tracking link code | PUBLISHER |
| GET | `/r/{code}` | Record a click and redirect (302) to the offer landing page | Public |
| POST | `/api/postbacks` | Report a conversion for a tracked click (201, or 200 if already recorded) | API token, own campaigns |
| PATCH | `/api/commissions/{id}` | Validate or reject a pending commission | ADVERTISER, own campaigns |
| GET | `/api/campaigns/{id}/budget` | Total, committed and remaining budget | ADVERTISER, own campaigns |
| GET | `/api/campaigns/{id}/performance` | Performance of one campaign | ADVERTISER, own campaigns |
| GET | `/api/publishers/me/dashboard` | Dashboard of the authenticated publisher | PUBLISHER |
| GET | `/api/advertisers/me/dashboard` | Dashboard of the authenticated advertiser | ADVERTISER |

#### Postback example

```http
POST /api/postbacks
Authorization: Bearer <apiToken>
Content-Type: application/json
```

```json
{
  "clickId": "3f1c2b7e-8a4d-4c55-9a1e-2b6f0d9e7c11",
  "orderId": "ORD-1001",
  "type": "VENTE",
  "orderAmount": 499.90
}
```

`type` is `INSCRIPTION` or `VENTE`. `orderAmount` is required for `CPA_PERCENT` campaigns.

#### API tokens

`POST /api/postbacks` is called server to server and only accepts an API token; a JWT is refused with `401`,
and an API token is refused with `401` on every other protected route. The advertiser manages its tokens with its JWT:

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/advertisers/me/api-tokens` | Create a token: `{ "name": "Shop prod", "lifetime": "THIRTY_DAYS" }` | 201 |
| GET | `/api/advertisers/me/api-tokens` | List the advertiser's tokens (without their value) | 200 |
| DELETE | `/api/advertisers/me/api-tokens/{id}` | Revoke a token | 204 |

`lifetime` is `ONE_DAY`, `SEVEN_DAYS`, `THIRTY_DAYS`, `ONE_YEAR` or `NEVER`. The token (`afl_...`) is returned once, at creation,
and stored only as a SHA-256 hash. Suspending the advertiser revokes all its API tokens permanently.

#### Business rules

- A postback is idempotent per advertiser and `orderId`: sending it again returns the existing conversion.
- The click must be billable, at most 30 days old, and belong to an active participation.
- `CPL` campaigns accept `INSCRIPTION`; `CPA_FIXED` and `CPA_PERCENT` accept `VENTE`; `CPC` accepts both and creates no commission on postback.
- A commission reserves its amount from the campaign budget; rejecting the commission releases it. When the remaining budget reaches 0, the campaign is paused.
- Before the first reservation, the budget endpoint returns the campaign budget with nothing committed.
- Postbacks are rate limited per advertiser (Bucket4j), 5 requests per minute by default. Override with the `POSTBACK_RATE_LIMIT_PER_MINUTE` environment variable.

## Database Migrations

Flyway manages database schema changes.

Migration scripts are located in:

```text
src/main/resources/db/migration/
```

The initial profile migration is:

```text
V1__create_profile_tables.sql
```

It creates the profile-related tables:

- `profile`
- `publisher`
- `advertiser`

The application uses Flyway to apply migrations and Hibernate's `ddl-auto: validate` setting to validate the entity mappings against the existing schema.

## Error Handling

The application uses a centralized `GlobalExceptionHandler` to handle API errors.

Handled scenarios include:

- Invalid request bodies and validation failures.
- Missing resources.
- Duplicate email addresses.
- Invalid profile or campaign status transitions.
- Invalid campaign status parameters.
- Unexpected server-side errors.

HTTP status codes depend on the exception and operation. For example, successful creation returns `201 Created`, successful status changes return `204 No Content`, and missing resources return `404 Not Found`.

## Testing

Run the complete verification lifecycle:

```powershell
mvn clean verify
```

The test suite includes unit tests and integration tests.

Integration tests use Testcontainers to provision temporary PostgreSQL databases. Docker Desktop must be running before executing the full test suite.

Check Docker availability:

```powershell
docker info
```

### JaCoCo coverage report

After verification, open:

```text
target/site/jacoco/index.html
```

JaCoCo measures test coverage and the Maven verification lifecycle enforces the configured coverage thresholds.

## SonarQube Analysis

SonarQube provides static code analysis to help identify:

- Bugs and potential vulnerabilities.
- Security hotspots.
- Code smells.
- Code duplication.
- Test coverage.
- Maintainability issues.

JaCoCo and SonarQube serve different purposes: JaCoCo measures test coverage, while SonarQube provides a broader view of code quality and maintainability.

Run the analysis using the SonarQube configuration available in the project:

```powershell
mvn clean verify sonar:sonar
```

Make sure your SonarQube server and project configuration are available before running the analysis.

## Project Structure

```text
src/
└── main/
    ├── java/
    │   └── ma/affilatelink/
    │       ├── affiliate/
    │       │   ├── config/
    │       │   ├── controllers/
    │       │   ├── dto/
    │       │   ├── entities/
    │       │   ├── enums/
    │       │   ├── listeners/
    │       │   ├── repositories/
    │       │   ├── services/
    │       │   │   └── implementation/
    │       │   └── util/
    │       ├── common/
    │       │   └── exceptions/
    │       ├── offer/
    │       │   ├── api/
    │       │   ├── controllers/
    │       │   ├── dto/
    │       │   ├── entities/
    │       │   ├── enums/
    │       │   ├── listeners/
    │       │   ├── repositories/
    │       │   └── services/
    │       │       └── implementation/
    │       ├── profil/
    │       │   ├── api/
    │       │   ├── controllers/
    │       │   ├── dto/
    │       │   ├── entities/
    │       │   ├── enums/
    │       │   ├── events/
    │       │   ├── repositories/
    │       │   └── services/
    │       │       └── implementation/
    │       └── AffiliateLinkApplication.java
    └── resources/
        ├── application.yaml
        └── db/
            └── migration/
```

## License

This project is developed as part of an educational software engineering project.