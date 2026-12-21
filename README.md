# QueroIsso

QueroIsso is a demand-driven marketplace where consumers publish purchase requests and merchants respond with personalized offers.

The project is under active development and focuses on building a maintainable backend using Java, Spring Boot, and PostgreSQL while applying software engineering, security, and automated testing practices.

## Technologies

- **Backend:** Java 21, Spring Boot, Spring MVC, Spring Security, Jakarta Bean Validation.
- **Persistence:** PostgreSQL, Spring Data JPA, Hibernate, Flyway.
- **Testing:** JUnit, Mockito, Spring Boot Test, MockMvc, Postman.
- **Infrastructure:** Docker, Docker Compose, Maven, GitHub Actions.

## Requirements

- JDK 21
- Docker Desktop with Linux containers

The Maven Wrapper is included; a global Maven installation is not required.

## Local development

Run these commands from the repository root:

1. Copy `.env.example` to `.env` and replace `POSTGRES_PASSWORD` with a unique local password. `.env` is ignored by Git.
2. Start PostgreSQL: `docker compose up -d db`.
3. Check its health: `docker compose ps`.
4. Start the application:

   - Windows: `.\mvnw.cmd spring-boot:run`
   - Linux/macOS: `./mvnw spring-boot:run`

Spring Boot imports the local `.env` when started from the repository root. Operating system environment variables can override its values. The database is published only on `127.0.0.1`; set `POSTGRES_PORT` in `.env` if port 5432 is occupied.

To stop PostgreSQL, run `docker compose down`. Its data remains in the named volume.

## Consumer authentication

The API uses Spring Security with server-side HTTP sessions and CSRF protection. Passwords are stored as BCrypt hashes. Consumer email addresses are matched case-insensitively during registration and login.

### Obtain a CSRF token

Call `GET /api/csrf` before submitting a registration or login request. The endpoint returns `200 OK` with the header name and token:

```json
{
  "headerName": "X-CSRF-TOKEN",
  "token": "<csrf-token>"
}
```

Keep the `JSESSIONID` cookie from the response and use it together with the returned token in the specified HTTP header for subsequent POST requests. A missing or invalid CSRF token results in `403 Forbidden`.

### Register a consumer

Register a consumer with `POST /api/consumers` and a JSON body:

```json
{
  "email": "consumer@example.com",
  "password": "password123"
}
```

A successful request returns `201 Created` with the account ID, email, and creation time. Invalid input returns `400 Bad Request`; an email already registered, regardless of letter case, returns `409 Conflict`. Passwords and hashes are never included in the registration response. Registration does not authenticate the consumer.

Passwords must contain 8 to 128 characters and must not exceed 72 bytes when encoded as UTF-8. The byte limit applies to non-ASCII characters as well.

### Log in

Send `POST /api/consumers/login` with the email and password in the same JSON format shown above. Include the session cookie and a valid CSRF token.

| Status | Description |
| --- | --- |
| `204 No Content` | Credentials accepted and authentication stored in the session. |
| `400 Bad Request` | Invalid request, including a password exceeding the BCrypt byte limit. |
| `401 Unauthorized` | Unknown email or incorrect password. Both return the same error message. |
| `403 Forbidden` | Missing or invalid CSRF token. |

On successful login, the server rotates the existing session ID to protect against session fixation and invalidates the previous CSRF token. The client should keep the new session cookie and request a fresh token from `GET /api/csrf` before submitting another protected POST request.

### Current consumer profile

In the account domain, an account represents the consumer's identity, credentials, and account lifecycle. A profile represents the consumer-facing information available to the authenticated consumer. `ConsumerAccountResponse` is the registration response (`id`, `email`, `createdAt`), while `ConsumerProfileResponse` is the current consumer response (`id`, `email`). Both expose only the fields needed by their respective API contracts; credentials and password hashes are internal account data.

`GET /api/consumers/me` retrieves the current consumer's profile from the authenticated session. It returns `200 OK` for an authenticated consumer, `401 Unauthorized` without an authenticated session, and `403 Forbidden` for an authenticated user without the consumer role. Send the current session cookie; no CSRF header is required for this GET request.

Example response:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "email": "consumer@example.com"
}
```

### Log out

After login, call `GET /api/csrf` with the current session cookie to obtain a new token. Send `POST /api/consumers/logout` with that cookie and the new CSRF header. The request has no body.

| Status | Description |
| --- | --- |
| `204 No Content` | The server invalidates the session and expires `JSESSIONID`. The previous session can no longer access `GET /api/consumers/me`. |
| `403 Forbidden` | The CSRF token is missing or invalid. An authenticated session remains active. |

### Example flow (PowerShell)

From a terminal with the application running locally:

```powershell
$baseUrl = 'http://localhost:8080'
$csrf = Invoke-RestMethod "$baseUrl/api/csrf" -SessionVariable session
$headers = @{}
$headers[$csrf.headerName] = $csrf.token
$body = @{
    email = "consumer-$([guid]::NewGuid())@example.com"
    password = 'password123'
} | ConvertTo-Json

Invoke-RestMethod "$baseUrl/api/consumers" -Method Post -WebSession $session `
    -Headers $headers -ContentType 'application/json' -Body $body

Invoke-RestMethod "$baseUrl/api/consumers/login" -Method Post -WebSession $session `
    -Headers $headers -ContentType 'application/json' -Body $body

Invoke-RestMethod "$baseUrl/api/consumers/me" -WebSession $session

$csrf = Invoke-RestMethod "$baseUrl/api/csrf" -WebSession $session
$headers[$csrf.headerName] = $csrf.token

Invoke-RestMethod "$baseUrl/api/consumers/logout" -Method Post -WebSession $session `
    -Headers $headers
```

The `WebSession` object preserves cookies between requests, including the updated session cookie after login.

## Product categories

The API provides a predefined product category catalog that will be used when publishing purchase requests. Categories are persisted in PostgreSQL and initialized through Flyway migrations.

### List product categories

`GET /api/categories` returns all available product categories ordered by their identifiers.

An authenticated HTTP session is required. A successful request returns `200 OK`, while an unauthenticated request returns `401 Unauthorized`. No CSRF token is required for this GET request.

Each category contains a stable identifier, a unique code, and a display name.

Example response item:

```json
{
  "id": 1,
  "code": "ELECTRONICS",
  "name": "Electronics"
}
```

The initial catalog contains eight categories. Category management operations are not exposed through the API.

## Postman collection

The repository includes the `QueroIsso API` collection managed through Postman Native Git. The [postman/](postman/) directory contains the versioned collection and environment definitions.

Workspace-specific configuration and sensitive runtime values are kept local and must not be committed.

| Folder | Purpose |
| --- | --- |
| `Consumer / Account` | Requests to register a consumer and read the current profile. |
| `Consumer / Authentication` | Requests to log in and log out. |
| `Security` | Request to obtain or refresh the CSRF token for the current session. |
| `Test Scenarios / Consumer Authentication / Authentication Lifecycle` | Ordered requests with assertions for the full authentication flow. |
| `Reference Data` | Requests to retrieve reference data, including the product category catalog. |

To run the consumer authentication flow:

1. Start PostgreSQL and the application using the local development instructions above.
2. In the Postman desktop app, connect the repository root to the project workspace and select Local View.
3. Select `QueroIsso - Local`. Set `baseUrl` to `http://localhost:8080` and `consumerPassword` to a synthetic test password such as `password123` in your local environment. Clear any existing `JSESSIONID` cookie for the API before starting a new run.
4. Run the `Authentication Lifecycle` folder in request order (01 through 10). Keep the cookie jar enabled so the requests can share the session where required.

The scenario checks anonymous access, registers a consumer with a unique test email, logs in, verifies the profile, refreshes the CSRF token, and logs out. It checks cookie expiration and confirms that the profile returns `401` after logout. Scripts set `consumerEmail`, `consumerId`, and `csrfToken` as needed during the run. Keep runtime values and actual credentials out of the versioned environment.

Edit the collection in Postman Local View and commit its YAML changes with the corresponding API changes. Review exported environment values and scripts before staging them.

## Tests

With the local PostgreSQL service running, execute the tests from the repository root:

- Windows: `.\mvnw.cmd verify`
- Linux/macOS: `./mvnw verify`

Integration tests use the configured database and generate unique test email addresses. They cover registration, login, CSRF protection, session ID rotation, profile access and isolation, and logout. The logout tests verify session invalidation, cookie expiration, and continued profile access when logout is rejected for missing or invalid CSRF. GitHub Actions runs the build and tests on pull requests targeting `main`.

## Current status

Consumer registration, email/password login with HTTP sessions, CSRF protection, authenticated profile retrieval, consumer logout, and product category catalog retrieval are implemented.

Purchase request management is under development. Geographic reference data, merchant accounts, and commercial offers are planned.
