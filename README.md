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

## Consumer registration

Register a consumer with `POST /api/consumers` and a JSON body:

```json
{
  "email": "consumer@example.com",
  "password": "password123"
}
```

A successful request returns `201 Created` with the account ID, email, and creation time. Invalid input returns `400 Bad Request`; an email already registered, regardless of letter case, returns `409 Conflict`. Passwords are stored as BCrypt hashes and are not included in the response. Registration does not create an authenticated session or grant access to consumer-owned resources.

Passwords must contain 8 to 128 characters and must not exceed 72 bytes when encoded as UTF-8. The byte limit applies to non-ASCII characters as well.

## Tests

With the local PostgreSQL service running, run `.\mvnw.cmd test` from the repository root. The consumer registration tests use the configured database and create accounts with unique test email addresses.

## Current status

The first consumer registration endpoint and its database migration are implemented. Authentication, purchase intentions, merchant accounts, and offers are not implemented yet.
