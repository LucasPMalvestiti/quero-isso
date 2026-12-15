# QueroIsso

QueroIsso is a demand-driven marketplace where consumers publish purchase intentions and merchants respond with personalized offers. The product scope and open decisions are recorded in [PRODUCT.md](PRODUCT.md).

## Requirements

- JDK 21
- Docker Desktop with Linux containers

The Maven Wrapper is included; a global Maven installation is not required.

## Local development

Run these commands from the repository root:

1. Copy `.env.example` to `.env` and replace `POSTGRES_PASSWORD` with a unique local password. `.env` is ignored by Git.
2. Start PostgreSQL: `docker compose up -d db`.
3. Check its health: `docker compose ps`.
4. Start the application on Windows: `.\mvnw.cmd spring-boot:run`.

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

## Postman collection

The repository includes a versioned Postman collection managed through Postman Native Git. The [postman/](postman/) directory contains the YAML collection, requests, scripts, and local development environment. The [.postman/resources.yaml](.postman/resources.yaml) file maps these resources to the associated Postman workspace.

To run the consumer authentication flow:

1. Start PostgreSQL and the application using the local development instructions above.
2. In the Postman desktop app, connect the repository root to the project workspace and select Local View.
3. Select the `QueroIsso - Local` environment and clear any existing `JSESSIONID` cookie for the local API before starting a new run.
4. Open the `QueroIsso API` collection and run the `Consumer Authentication` folder in request order (01 through 07), with the cookie jar enabled for requests that require a session.

The collection checks profile access without a session, obtains a CSRF token, checks anonymous session access, registers a consumer with a unique test email, logs in, verifies the authenticated profile, and checks access without the session cookie. Its scripts capture the CSRF token and registered consumer ID automatically and assert the expected HTTP responses and profile fields.

The environment uses a local API URL and a synthetic test password. Keep actual credentials, session cookies, and generated CSRF tokens out of version control. After a successful login, obtain a fresh CSRF token before another protected POST request.

Edit the collection in Postman Local View and commit its YAML changes with the corresponding API changes. Review exported environment values and scripts before staging them.

## Tests

With the local PostgreSQL service running, run `.\mvnw.cmd verify` from the repository root. Integration tests use the configured database and generate unique test email addresses. They cover registration, login, CSRF protection, session ID rotation, profile access and isolation, and logout. The logout tests verify session invalidation, cookie expiration, and continued profile access when logout is rejected for missing or invalid CSRF. GitHub Actions runs the build and tests on pull requests targeting `main`.

## Current status

Consumer registration, email/password login with HTTP sessions, CSRF protection, authenticated profile retrieval, consumer logout, and the initial database migration are implemented. Purchase intentions, merchant accounts, and offers are planned.
